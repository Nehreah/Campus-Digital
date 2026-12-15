#!/usr/bin/env python3
"""Inventario reproducible de M17.01. No ejecuta HTML, ni instala o compila APK."""
import argparse
from collections import Counter
from hashlib import sha256
import json
from pathlib import Path
import re
import sys
import zipfile

ATLAS = 'content/memoria/borradores/atlas_historico.html'
DESTINO = 'app/src/main/kotlin/com/campusdigital/navegacion/Destino.kt'
NAVEGACION = 'app/src/main/kotlin/com/campusdigital/navegacion/NavegacionPrincipal.kt'
GRAFO = 'app/src/main/kotlin/com/campusdigital/navegacion/GrafoMemoria.kt'
PANTALLA = 'feature/historia/src/main/kotlin/com/campusdigital/feature/historia/PantallaHistoria.kt'
ARCHIVOS = [ATLAS, DESTINO, NAVEGACION, PANTALLA, 'feature/historia/build.gradle.kts',
            'settings.gradle.kts', 'gradle/libs.versions.toml', 'gradle/wrapper/gradle-wrapper.properties',
            'app/build.gradle.kts', 'app/src/main/AndroidManifest.xml', 'SECURITY.md']
RECURSOS = ['campus/campus.db', 'mapa-campus/campus.vector.json', 'mapa-campus/campus.vector.sha256',
            'mapa-campus/senderos.geojson', 'mapa-campus/rutas.manifiesto.json', 'mapa-campus/accesos.tsv']

def hash_archivo(path):
    h = sha256()
    with path.open('rb') as f:
        for bloque in iter(lambda: f.read(1024*1024), b''):
            h.update(bloque)
    return h.hexdigest()

def eventos(texto):
    coincidencias = list(re.finditer(r'\bconst\s+allEvents\s*=\s*', texto))
    if len(coincidencias) != 1:
        raise ValueError('Se esperaba una declaración allEvents.')
    datos, _ = json.JSONDecoder().raw_decode(texto[coincidencias[0].end():])
    if not isinstance(datos, list) or not datos:
        raise ValueError('El inventario no es una lista no vacía.')
    for e in datos:
        if not isinstance(e, dict) or type(e.get('year')) is not int or not isinstance(e.get('geo'), str) or not isinstance(e.get('title'), str) or not e['title'].strip() or not isinstance(e.get('refs'), list) or not all(isinstance(r, str) and r for r in e['refs']):
            raise ValueError('Registro histórico sin estructura mínima.')
    return datos

def auditar(raiz):
    errores = []
    hashes = {}
    for ruta in ARCHIVOS:
        p = raiz / ruta
        if p.is_file(): hashes[ruta] = hash_archivo(p)
        else: errores.append(f'Falta archivo de integración: {ruta}')
    def leer(ruta):
        p = raiz / ruta
        return p.read_text(encoding='utf-8') if p.is_file() else ''
    d, n, p = leer(DESTINO), leer(NAVEGACION), leer(PANTALLA)
    # Contrato estático de cinco destinos; admite el grafo anidado desde 17.17.
    destinos = re.findall(r'^\s*([A-Z]+)\("([^"\n]+)",\s*"([^"\n]+)"', d, re.M)
    if [x[1] for x in destinos] != ['perfil','carrera','campus','asuntos','historia']:
        errores.append('Cambió el contrato de cinco rutas de partida.')
    g = leer(GRAFO)
    if g:
        hashes[GRAFO] = hash_archivo(raiz / GRAFO)
        if 'grafoMemoria(controlador, componente.progresoMemoria)' not in n or 'route = Destino.HISTORIA.ruta' not in g or 'PantallaHistoria(' not in g:
            errores.append('No se encontró el enlace al grafo de Memoria.')
    elif not re.search(r'composable\(Destino\.HISTORIA\.ruta\)\s*\{\s*PantallaHistoria\(', n):
        errores.append('No se encontró el enlace a la pantalla provisional.')
    if 'include(":feature:historia")' not in leer('settings.gradle.kts') or 'implementation(project(":feature:historia"))' not in leer('app/build.gradle.kts'):
        errores.append('Módulo Historia no conectado al proyecto.')
    if 'fun PantallaHistoria(' not in p:
        errores.append('No se encontró el punto de entrada de Historia.')
    inventario = {}
    try:
        e = eventos(leer(ATLAS))
        inventario = {'registros':len(e), 'territorios':dict(sorted(Counter(x['geo'] for x in e).items())),
                      'anio_min':min(x['year'] for x in e), 'anio_max':max(x['year'] for x in e),
                      'referencias_distintas':len({r for x in e for r in x['refs']})}
        if inventario['territorios'] != {'América Latina':22, 'Colombia':15, 'Cali / Univalle':13}:
            errores.append('El inventario difiere del atlas aprobado: revisar cambios editoriales.')
    except (ValueError, TypeError) as exc:
        errores.append('Atlas: '+str(exc))
    apks = []
    for path in sorted((raiz/'docs').glob('*.apk')):
        apks.append({'ruta':path.relative_to(raiz).as_posix(), 'bytes':path.stat().st_size, 'sha256':hash_archivo(path),
                     'zip_legible':zipfile.is_zipfile(path), 'nota':'Binario histórico; no acredita release actual.'})
    recursos = {r: any((raiz / base / r).is_file() for base in ['app/src/main/assets','feature/campus/src/main/assets','app/build/generated/assets/campus']) for r in RECURSOS}
    return {'contrato':'17.01-base-v1', 'sha256_archivos':hashes, 'rutas':[list(x) for x in destinos],
            'inventario_borrador':inventario, 'recursos_locales':recursos,
            'fuentes_campus_presentes':(raiz/'content/campus/fuentes').is_dir(),
            'apk_historicos':apks, 'errores_estaticos':errores,
            'nota':'No valida hechos históricos, permisos fusionados, compilación ni rendimiento. Un resultado sin errores no autoriza publicación.'}

def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument('--raiz', type=Path, default=Path(__file__).resolve().parents[2])
    ap.add_argument('--salida', type=Path)
    args = ap.parse_args()
    resultado = auditar(args.raiz)
    texto = json.dumps(resultado, ensure_ascii=False, indent=2) + '\n'
    if args.salida: args.salida.write_text(texto, encoding='utf-8')
    else: print(texto, end='')
    return int(bool(resultado['errores_estaticos']))

if __name__ == '__main__': sys.exit(main())
