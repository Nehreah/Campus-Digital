#!/usr/bin/env python3
"""Mide un APK existente y estima el efecto de conservar una ABI (sin recompilar)."""
import argparse
import collections
import json
from pathlib import Path
import zipfile

def medir(apk):
    grupos, abis, libs = collections.Counter(), collections.Counter(), collections.Counter()
    with zipfile.ZipFile(apk) as z:
        for i in z.infolist():
            p = i.filename.split('/')
            grupo = 'dex' if len(p) == 1 and i.filename.endswith('.dex') else p[0] if len(p) > 1 else 'otros'
            grupos[grupo] += i.compress_size
            if len(p) >= 3 and p[0] == 'lib':
                abis[p[1]] += i.compress_size
                libs[p[2]] += i.compress_size
    return dict(bytes_apk=apk.stat().st_size, grupos=dict(grupos), ABI=dict(abis), librerias=dict(libs),
                estimacion_debug_por_ABI={a:apk.stat().st_size-sum(abis.values())+n for a,n in abis.items()})

if __name__ == '__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('apk', type=Path)
    p.add_argument('--abi', help='Comprueba que el APK solo contiene la arquitectura indicada')
    p.add_argument('--limite-mib', type=float, help='Límite opcional para el APK ya compilado')
    a = p.parse_args()
    r = medir(a.apk)
    print(json.dumps(r, indent=2))
    if a.abi and set(r['ABI']) != {a.abi}:
        p.error('ABI nativa no coincide con la solicitada')
    if a.limite_mib is not None and r['bytes_apk'] > a.limite_mib*1048576:
        p.error('Supera el presupuesto de tamaño')
