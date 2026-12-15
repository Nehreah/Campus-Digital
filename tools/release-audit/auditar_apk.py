#!/usr/bin/env python3
"""Gate de empaquetado: no certifica firma, R8 efectivo ni ejecución Android."""
import argparse
from collections import Counter
import hashlib
import json
from pathlib import Path, PurePosixPath
import re
import sys
import zipfile

LIMITE = 25 * 1024 * 1024
REQUERIDOS = {
    'AndroidManifest.xml', 'classes.dex', 'resources.arsc',
    'assets/memoria/catalogo_publico.json', 'assets/objetos/config.properties',
    'assets/relatoria/relatoria_blanco.docx', 'assets/relatoria/relatoria_marcadores.docx',
    'assets/campus/campus.db', 'assets/campus/campus.db.sha256',
    'assets/mapa-campus/campus.pmtiles', 'assets/mapa-campus/campus.sha256',
    'assets/mapa-campus/senderos.geojson', 'assets/mapa-campus/accesos.tsv',
}


def sha(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()


def medir(apk, requeridos=REQUERIDOS):
    tam = apk.stat().st_size
    errores = []
    grupos, abis = Counter(), Counter()
    if tam > LIMITE:
        errores.append(f'APK supera {LIMITE} bytes')
    with zipfile.ZipFile(apk) as z:
        infos = z.infolist()
        nombres = {i.filename for i in infos}
        if len(nombres) != len(infos):
            errores.append('Entradas duplicadas')
        for i in infos:
            n = i.filename
            p = PurePosixPath(n)
            if p.is_absolute() or '..' in p.parts or '\\' in n:
                errores.append(f'Ruta inválida: {n}')
            if i.is_dir():
                continue
            grupo = 'otros'
            if n.startswith('assets/'):
                grupo = '/'.join(p.parts[:2])
                if n.startswith(('assets/memoria/editorial/', 'assets/memoria/borradores/', 'assets/memoria/fox/master/')) or p.name in {'catalogo_borrador.json', 'atlas_historico.html', 'autorizaciones_publicas.json'}:
                    errores.append(f'Material editorial no distribuible: {n}')
            elif n.startswith('lib/') and len(p.parts) >= 3:
                grupo = 'lib'
                abis[p.parts[1]] += i.compress_size
            elif n.startswith('res/') or n == 'resources.arsc':
                grupo = 'recursos'
            elif re.fullmatch(r'classes(?:[0-9]+)?\.dex', n):
                grupo = 'dex'
            grupos[grupo] += i.compress_size
        for n in sorted(set(requeridos) - nombres):
            errores.append(f'Recurso obligatorio ausente: {n}')
        for n in sorted(set(requeridos) & nombres):
            if not z.getinfo(n).file_size:
                errores.append(f'Recurso obligatorio vacío: {n}')
        if not abis:
            errores.append('No hay bibliotecas nativas; revisar MapLibre y SQLCipher')
        # Limita el trabajo de CRC sobre archivos anómalamente expandidos.
        if sum(i.file_size for i in infos) > 512 * 1024 * 1024:
            errores.append('Contenido expandido supera límite de auditoría de 512 MiB')
        elif z.testzip() is not None:
            errores.append('CRC incorrecto')
    return {'archivo': apk.name, 'sha256': sha(apk), 'bytes': tam,
            'margen_bytes': LIMITE - tam, 'grupos_comprimidos': dict(sorted(grupos.items())),
            'nativos_comprimidos_por_abi': dict(sorted(abis.items())), 'errores': errores}


def auditar(metadata, mapping, extras=()):
    datos = json.loads(metadata.read_text(encoding='utf-8'))
    if datos.get('variantName') != 'fossRelease':
        raise ValueError('Se exige la variante fossRelease')
    elementos = datos.get('elements', [])
    if not elementos:
        raise ValueError('No hay APK declarados')
    universales = [e for e in elementos if e.get('filters') == []]
    if len(universales) != 1:
        raise ValueError('Se exige exactamente un APK sin filtros (universal)')
    if not mapping.is_file() or not mapping.stat().st_size:
        raise ValueError('Falta mapping.txt no vacío de la compilación release')
    informes, nombres = [], set()
    for e in elementos:
        n = e['outputFile']
        if Path(n).name != n or '\\' in n or not n.endswith('.apk') or n in nombres:
            raise ValueError('Nombre APK inválido o duplicado')
        nombres.add(n)
        filtros = e.get('filters')
        if not isinstance(filtros, list):
            raise ValueError('Filtros APK no declarados')
        informe = medir(metadata.parent / n, REQUERIDOS | set(extras))
        informe['filtros'] = filtros
        informes.append(informe)
    universal = next(i for i in informes if not i['filtros'])
    for i in informes:
        for f in i['filtros']:
            if f.get('filterType') == 'ABI':
                abi = f.get('value', f.get('identifier'))
                if abi not in i['nativos_comprimidos_por_abi'] or abi not in universal['nativos_comprimidos_por_abi']:
                    i['errores'].append(f'ABI declarada no incluida: {abi}')
    return {'variante': 'fossRelease', 'limite_bytes': LIMITE,
            'mapping_sha256': sha(mapping), 'apk': informes,
            'aprobado_empaquetado': not any(i['errores'] for i in informes),
            'acreditacion_release': False}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--metadata', type=Path, required=True)
    p.add_argument('--mapping', type=Path, required=True)
    p.add_argument('--requerir-asset', action='append', default=[], help='Ruta completa assets/... del paquete inicial adicional')
    args = p.parse_args()
    try:
        r = auditar(args.metadata, args.mapping, args.requerir_asset)
    except (OSError, ValueError, TypeError, KeyError, AttributeError, zipfile.BadZipFile, RuntimeError) as e:
        print(f'Auditoría bloqueada: {e}', file=sys.stderr)
        return 2
    print(json.dumps(r, indent=2, ensure_ascii=False))
    return 0 if r['aprobado_empaquetado'] else 1


if __name__ == '__main__':
    raise SystemExit(main())
