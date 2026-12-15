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
    'assets/mapa-campus/campus.vector.json', 'assets/mapa-campus/campus.vector.sha256',
    'assets/mapa-campus/senderos.geojson', 'assets/mapa-campus/rutas.manifiesto.json',
}


def sha(path):
    with path.open('rb') as f:
        return hashlib.file_digest(f, 'sha256').hexdigest()


def verificar_contenido(z, nombres, errores, *, modo_debug=False):
    """Control semántico mínimo; CI conserva la verificación editorial independiente."""
    def leer(nombre, maximo):
        if z.getinfo(nombre).file_size > maximo:
            raise ValueError(f'{nombre}: supera el límite')
        return z.read(nombre)
    try:
        prefijo = 'assets/mapa-campus/'
        vector, firma = prefijo+'campus.vector.json', prefijo+'campus.vector.sha256'
        grafo, accesos = prefijo+'senderos.geojson', prefijo+'accesos.tsv'
        manifiesto = prefijo+'rutas.manifiesto.json'
        if {vector, firma} <= nombres:
            raw = leer(vector, 4*1024*1024)
            if hashlib.sha256(raw).hexdigest() != leer(firma,65).decode().strip():
                errores.append('Hash del plano vectorial no coincide')
            mapa = json.loads(raw)
            if mapa.get('version') != 1 or not {'campus_edificios','campus_vias'} <= {e.get('capa') for e in mapa.get('elementos',[])}:
                errores.append('Plano sin geometrías requeridas')
            if {grafo,manifiesto} <= nombres:
                geo = leer(grafo,8*1024*1024)
                g = json.loads(geo)
                if not g.get('features') or not g.get('campus_graph',{}).get('nodos'):
                    errores.append('Grafo peatonal vacío')
                if not mapa.get('osm_normalizado_sha256') or mapa.get('osm_normalizado_sha256') != g.get('campus_graph',{}).get('osm_sha256'):
                    errores.append('Plano y grafo provienen de extractos distintos')
                m = json.loads(leer(manifiesto, 4096))
                huella = hashlib.sha256(geo).hexdigest()
                if m.get('version') != 1 or m.get('modo') != 'seleccion_manual' or m.get('grafo_sha256') != huella or type(m.get('accesos_revisados')) is not bool:
                    errores.append('Manifiesto de rutas inválido')
                if m.get('accesos_revisados') is True:
                    if accesos not in nombres:
                        errores.append('Faltan accesos revisados')
                    else:
                        tsv = leer(accesos,2*1024*1024).decode().splitlines()
                        if len(tsv)<3 or tsv[0] != 'grafo_sha256\t'+huella:
                            errores.append('Accesos vacíos o de otro grafo')
                elif accesos in nombres:
                    errores.append('Accesos no revisados incluidos en el APK')
        memoria='assets/memoria/catalogo_publico.json'
        if memoria in nombres:
            m = json.loads(leer(memoria,2*1024*1024))
            if any(not isinstance(m.get(k),list) for k in ('acontecimientos','afirmaciones','evidencias','fuentes')):
                errores.append('Catálogo público de Memoria inválido')
            elif not modo_debug and any(not m[k] for k in ('acontecimientos','afirmaciones','evidencias','fuentes')):
                errores.append('Catálogo público de Memoria sin hechos respaldados')
        campus='assets/campus/campus.db'
        if {campus,campus+'.sha256'} <= nombres:
            db=leer(campus,32*1024*1024)
            if not db.startswith(b'SQLite format 3\0') or hashlib.sha256(db).hexdigest() != leer(campus+'.sha256',65).decode().strip():
                errores.append('Base inicial de Campus inválida o hash distinto')
        manifiestos=sorted(n for n in nombres if re.fullmatch(r'assets/horarios/[^/]+/manifiesto\.json', n))
        if not manifiestos:
            errores.append('No existe paquete inicial de horarios offline')
        for ruta in manifiestos:
            m=json.loads(leer(ruta,8192))
            periodo=ruta.split('/')[-2]
            tabla=ruta.rsplit('/',1)[0]+'/bloques.json'
            if tabla not in nombres or m.get('periodo') != periodo or m.get('tabla') != 'bloques.json' or m.get('esquema') != 1:
                errores.append(f'Paquete horario incompleto o inválido: {periodo}')
                continue
            raw=leer(tabla,32*1024*1024)
            bloques=json.loads(raw)
            if not isinstance(bloques,list) or not bloques or m.get('filas') != len(bloques) or m.get('sha256') != hashlib.sha256(raw).hexdigest():
                errores.append(f'Tabla horario vacía o hash distinto: {periodo}')
    except (ValueError,TypeError,KeyError,AttributeError,UnicodeError) as e:
        errores.append(f'Contenido de assets inválido: {e}')


def medir(apk, requeridos=REQUERIDOS, *, modo_debug=False):
    tam = apk.stat().st_size
    errores = []
    grupos, abis = Counter(), Counter()
    if tam > LIMITE and not modo_debug:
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
                if n in {'assets/mapa-campus/campus.pmtiles','assets/mapa-campus/campus.sha256'}:
                    errores.append('Formato cartográfico legado que ocupa espacio innecesario: '+n)
                if n.startswith(('assets/memoria/editorial/', 'assets/memoria/borradores/', 'assets/memoria/fox/master/')) or p.name in {'catalogo_borrador.json', 'atlas_historico.html', 'autorizaciones_publicas.json'}:
                    errores.append(f'Material editorial no distribuible: {n}')
            elif n.startswith('lib/') and len(p.parts) >= 3:
                grupo = 'lib'
                abis[p.parts[1]] += i.compress_size
                if p.name == 'libmaplibre.so':
                    errores.append('MapLibre residual en el APK ligero: '+n)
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
        verificar_contenido(z, nombres, errores, modo_debug=modo_debug)
        if not abis:
            errores.append('No hay bibliotecas nativas; revisar SQLCipher')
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
