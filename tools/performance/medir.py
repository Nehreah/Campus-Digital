#!/usr/bin/env python3
"""Medición manual de arranque en frío de proceso y PSS, sin borrar datos."""
import argparse
import hashlib
import json
import math
import re
import statistics
import subprocess
import time
from pathlib import Path

SCENARIOS = ('offline', 'online')
PACKAGE = re.compile(r'[A-Za-z][\w]*(?:\.[A-Za-z][\w]*)+', re.ASCII)
ACTIVITY = re.compile(r'(?:\.?[A-Za-z_$][\w$]*)(?:\.[A-Za-z_$][\w$]*)*', re.ASCII)


def startup_ms(raw):
    if not re.search(r'^Status:\s*ok\s*$', raw, re.M | re.I):
        raise ValueError('No se confirmó el arranque')
    if re.search(r'^Warning:|^Error:', raw, re.M | re.I):
        raise ValueError('Arranque con advertencia o error')
    state = re.search(r'^LaunchState:\s*(\w+)', raw, re.M)
    if state and state[1] != 'COLD':
        raise ValueError('Arranque no frío')
    values = re.findall(r'^TotalTime:\s*(\d+)\s*$', raw, re.M)
    if len(values) != 1 or int(values[0]) <= 0:
        raise ValueError('TotalTime inválido')
    return int(values[0])


def pss_kib(raw):
    values = re.findall(r'^\s*TOTAL PSS:\s*(\d+)\b', raw, re.M)
    if len(values) != 1 or int(values[0]) <= 0:
        raise ValueError('PSS ausente, ambiguo o inválido')
    return int(values[0])


def summarize(values):
    if not isinstance(values, list) or len(values) < 10 or any(type(v) is not int or v <= 0 for v in values):
        raise ValueError('Se requieren al menos diez muestras enteras positivas')
    ordered = sorted(values)
    return {'n': len(values), 'median': statistics.median(values),
            'p90': ordered[math.ceil(.9 * len(values)) - 1]}


def compare(before, after):
    keys = ('schema', 'package', 'activity', 'device_model', 'build_fingerprint', 'sdk', 'scenario', 'settle_seconds', 'fixture')
    if any(k not in before or k not in after or before[k] != after[k] for k in keys):
        raise ValueError('Entornos o condiciones no comparables')
    if before['schema'] != 1 or before['scenario'] not in SCENARIOS:
        raise ValueError('Formato de reporte no admitido')
    if before.get('variant') != 'fossRelease' or after.get('variant') != 'fossRelease':
        raise ValueError('Solo comparar FOSS release')
    for report in (before, after):
        if not re.fullmatch(r'[0-9a-f]{64}', report.get('apk_sha256', '')):
            raise ValueError('Falta SHA-256 del APK')
    result = {}
    for metric in ('startup_ms', 'pss_kib'):
        a, b = summarize(before[metric]), summarize(after[metric])
        if a['n'] != b['n']:
            raise ValueError('Número de muestras distinto')
        result[metric] = {'before': a, 'after': b,
                          'median_change_pct': round(100*(b['median']/a['median']-1), 2),
                          'p90_change_pct': round(100*(b['p90']/a['p90']-1), 2)}
    if len(before['startup_ms']) != len(before['pss_kib']) or len(after['startup_ms']) != len(after['pss_kib']):
        raise ValueError('Muestras no emparejadas')
    return result


def capture(args):
    if not PACKAGE.fullmatch(args.package) or not ACTIVITY.fullmatch(args.activity):
        raise ValueError('Componente Android inválido')
    if not 10 <= args.iterations <= 50 or not 1 <= args.settle <= 30:
        raise ValueError('Iteraciones 10–50; estabilización 1–30 segundos')
    if not args.test_device:
        raise ValueError('Confirme dispositivo de pruebas; se detendrá el proceso repetidamente')
    if not args.apk.is_file() or args.apk.suffix != '.apk':
        raise ValueError('Se requiere el APK release instalado')
    if not re.fullmatch(r'[A-Za-z0-9_.-]{1,60}', args.fixture):
        raise ValueError('Use un identificador de datos sintéticos, sin datos personales')
    def adb(*command):
        return subprocess.run(['adb', '-s', args.serial, *command], check=True,
                              capture_output=True, text=True, timeout=60).stdout.strip()
    def verify_connection():
        airplane = adb('shell', 'settings', 'get', 'global', 'airplane_mode_on')
        wifi = adb('shell', 'settings', 'get', 'global', 'wifi_on')
        if args.scenario == 'offline' and (airplane != '1' or wifi != '0'):
            raise ValueError('Modo avión y Wi-Fi apagado requeridos')
        if args.scenario == 'online' and airplane != '0':
            raise ValueError('Modo avión desactivado requerido')
    if adb('get-state') != 'device':
        raise ValueError('Dispositivo no disponible')
    # Verifica que el APK instalado corresponde al archivo de entrada (APK único).
    paths = adb('shell', 'pm', 'path', args.package).splitlines()
    if len(paths) != 1 or not paths[0].startswith('package:'):
        raise ValueError('Se requiere instalación de APK único, no splits')
    installed = paths[0].removeprefix('package:')
    if not re.fullmatch(r'/[A-Za-z0-9_./=+~-]+\.apk', installed):
        raise ValueError('Ruta APK instalada no reconocida')
    sha = hashlib.sha256(args.apk.read_bytes()).hexdigest()
    installed_hash = adb('shell', 'sha256sum', installed).split()
    if not installed_hash or installed_hash[0] != sha:
        raise ValueError('APK instalado distinto del archivo indicado')
    report = {'schema': 1, 'package': args.package, 'activity': args.activity,
              'device_model': adb('shell', 'getprop', 'ro.product.model'),
              'build_fingerprint': adb('shell', 'getprop', 'ro.build.fingerprint'),
              'sdk': adb('shell', 'getprop', 'ro.build.version.sdk'),
              'scenario': args.scenario, 'settle_seconds': args.settle,
              'fixture': args.fixture, 'variant': 'fossRelease', 'apk_sha256': sha,
              'startup_ms': [], 'pss_kib': []}
    for _ in range(args.iterations):
        verify_connection()
        adb('shell', 'am', 'force-stop', args.package)
        raw = adb('shell', 'am', 'start', '-W', '-n', f'{args.package}/{args.activity}')
        report['startup_ms'].append(startup_ms(raw))
        time.sleep(args.settle)
        report['pss_kib'].append(pss_kib(adb('shell', 'dumpsys', 'meminfo', args.package)))
        verify_connection()
    return report


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    subs = parser.add_subparsers(dest='command', required=True)
    c = subs.add_parser('capture')
    for flag in ('serial', 'package', 'activity', 'fixture'):
        c.add_argument('--'+flag, required=True)
    c.add_argument('--apk', type=Path, required=True)
    c.add_argument('--scenario', choices=SCENARIOS, required=True)
    c.add_argument('--iterations', type=int, default=10)
    c.add_argument('--settle', type=int, default=5)
    c.add_argument('--test-device', action='store_true')
    c.add_argument('--output', type=Path, required=True)
    d = subs.add_parser('compare')
    d.add_argument('before', type=Path)
    d.add_argument('after', type=Path)
    args = parser.parse_args()
    try:
        if args.command == 'capture':
            result = capture(args)
            with args.output.open('x', encoding='utf-8') as file:
                json.dump(result, file, indent=2, ensure_ascii=False)
                file.write('\n')
        else:
            print(json.dumps(compare(json.loads(args.before.read_text()), json.loads(args.after.read_text())), indent=2))
    except (ValueError, OSError, subprocess.SubprocessError, KeyError, TypeError) as error:
        parser.exit(1, f'Medición no válida: {error}\n')


if __name__ == '__main__':
    main()
