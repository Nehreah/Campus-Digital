#!/usr/bin/env python3
"""Verifica una APK FOSS debug de una ABI, sin certificar publicación ni ejecución."""
import argparse
import json
from pathlib import Path
import zipfile
from auditar_apk import medir

ABIS={'arm64-v8a','armeabi-v7a','x86','x86_64'}

def auditar_debug(metadata, abi):
    if abi not in ABIS:
        raise ValueError('ABI no admitida')
    m=json.loads(metadata.read_text())
    if m.get('variantName')!='fossDebug':
        raise ValueError('Se requiere variante fossDebug')
    elementos=m.get('elements',[])
    if len(elementos)!=1:
        raise ValueError('Se requiere un único APK para la ABI seleccionada')
    e=elementos[0]
    nombre=e['outputFile']
    if Path(nombre).name!=nombre or '\\' in nombre or not nombre.endswith('.apk'):
        raise ValueError('Nombre APK inválido')
    informe=medir(metadata.parent/nombre,modo_debug=True)
    if set(informe['nativos_comprimidos_por_abi'])!={abi}:
        informe['errores'].append('El APK incluye ABI distintas de la solicitada o ninguna')
    return dict(variante='fossDebug',abi=abi,apk=informe,
                aprobado_debug_empaquetado=not informe['errores'],acreditacion_release=False,
                prueba_android=False)

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--metadata',type=Path,required=True)
    p.add_argument('--abi',choices=sorted(ABIS),required=True)
    a=p.parse_args()
    try: r=auditar_debug(a.metadata,a.abi)
    except (OSError,ValueError,KeyError,TypeError,AttributeError,zipfile.BadZipFile) as e:
        print(json.dumps({'error':str(e),'acreditacion_release':False}));return 2
    print(json.dumps(r,ensure_ascii=False,indent=2))
    return 0 if r['aprobado_debug_empaquetado'] else 1

if __name__=='__main__': raise SystemExit(main())
