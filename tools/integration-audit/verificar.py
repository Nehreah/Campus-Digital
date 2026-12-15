#!/usr/bin/env python3
"""Preflight de integración y comparación binaria. Nunca acredita publicación."""
import argparse
import hashlib
import json
from pathlib import Path, PurePosixPath
import zipfile

ROOT = Path(__file__).resolve().parents[2]
BASE = (
    'gradlew', 'settings.gradle.kts', 'gradle/libs.versions.toml',
    'gradle/wrapper/gradle-wrapper.properties', 'gradle/wrapper/gradle-wrapper.jar',
    'app/build.gradle.kts', 'core/database/src/main/sqldelight/databases/7.db',
    'core/network/src/main/AndroidManifest.xml',
    'platform/bluetooth/src/main/AndroidManifest.xml',
    'platform/share/src/main/AndroidManifest.xml',
    'app/src/main/res/xml/seguridad_red.xml',
    'platform/share/src/main/res/xml/rutas_compartir.xml',
)


def sha256(path):
    with path.open('rb') as stream:
        return hashlib.file_digest(stream, 'sha256').hexdigest()


def preflight(root):
    faltan = [p for p in BASE if not (root / p).is_file()]
    return {'archivos_base_ausentes': faltan, 'preflight': 'bloqueado' if faltan else 'presencia comprobada',
            'publicacion_acreditada': False}


def inventario_apk(path):
    with zipfile.ZipFile(path) as z:
        entries = z.infolist()
        names = [x.filename for x in entries]
        if len(names) != len(set(names)) or not {'AndroidManifest.xml', 'classes.dex'} <= set(names):
            raise ValueError('APK inválido o entradas duplicadas')
        result = {}
        for entry in entries:
            name = PurePosixPath(entry.filename)
            if name.is_absolute() or '..' in name.parts or '\\' in entry.filename:
                raise ValueError('Ruta ZIP no segura')
            if entry.is_dir():
                continue
            with z.open(entry) as stream:
                result[entry.filename] = hashlib.file_digest(stream, 'sha256').hexdigest()
        return result


def comparar(a, b):
    if a.resolve() == b.resolve() or a.samefile(b):
        raise ValueError('Se requieren dos archivos distintos de compilaciones independientes')
    ia, ib = inventario_apk(a), inventario_apk(b)
    ha, hb = sha256(a), sha256(b)
    return {'sha256_a': ha, 'sha256_b': hb, 'bytes_identicos': ha == hb,
            'solo_a': sorted(ia.keys() - ib.keys()), 'solo_b': sorted(ib.keys() - ia.keys()),
            'entradas_distintas': sorted(k for k in ia.keys() & ib.keys() if ia[k] != ib[k]),
            'publicacion_acreditada': False}


def verificar_entrega(root, manifest):
    data = json.loads(manifest.read_text(encoding='utf-8'))
    entries = data['archivos']
    if not isinstance(entries, dict) or not entries:
        raise ValueError('Inventario vacío o inválido')
    errors = []
    for name, expected in entries.items():
        rel = PurePosixPath(name)
        path = root / name
        if rel.is_absolute() or '..' in rel.parts or '\\' in name or not path.resolve().is_relative_to(root.resolve()):
            raise ValueError('Ruta de inventario no segura')
        if not path.is_file() or sha256(path) != expected:
            errors.append(name)
    return {'verificados': len(entries) - len(errors), 'total': len(entries), 'diferencias': sorted(errors)}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest='command', required=True)
    p = sub.add_parser('preflight'); p.add_argument('--raiz', type=Path, default=ROOT)
    p = sub.add_parser('comparar-apk'); p.add_argument('a', type=Path); p.add_argument('b', type=Path)
    p = sub.add_parser('entrega'); p.add_argument('--raiz', type=Path, default=ROOT); p.add_argument('inventario', type=Path)
    args = parser.parse_args()
    try:
        if args.command == 'preflight':
            r = preflight(args.raiz); ok = not r['archivos_base_ausentes']
        elif args.command == 'comparar-apk':
            r = comparar(args.a, args.b); ok = r['bytes_identicos']
        else:
            r = verificar_entrega(args.raiz, args.inventario); ok = not r['diferencias']
    except (OSError, ValueError, KeyError, TypeError, zipfile.BadZipFile, RuntimeError) as e:
        r = {'error': str(e)}; ok = False
    print(json.dumps(r, ensure_ascii=False, indent=2))
    return 0 if ok else 1


if __name__ == '__main__':
    raise SystemExit(main())
