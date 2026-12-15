#!/usr/bin/env python3
"""Empaqueta un PMTiles vectorial revisado; no descarga datos ni genera geometría ficticia."""
import argparse
import gzip
import hashlib
import io
import json
from pathlib import Path
import struct
import tempfile

MAX_BYTES = 32 * 1024 * 1024
MAX_META = 1024 * 1024
CAPAS = {'campus_areas', 'campus_agua', 'campus_edificios', 'campus_vias', 'campus_zonas'}


def validar(datos):
    if not 128 <= len(datos) <= MAX_BYTES or datos[:8] != b'PMTiles\x03':
        raise ValueError('PMTiles v3 inválido o fuera del límite')
    partes = struct.unpack_from('<8Q', datos, 8)
    fin = 127
    for i in range(0, 8, 2):
        offset, size = partes[i:i+2]
        if offset < fin or offset + size > len(datos) or (i != 4 and size == 0):
            raise ValueError('Secciones inválidas')
        fin = offset + size
    if partes[0] + partes[1] > 16384 or not 1 <= partes[3] <= MAX_META:
        raise ValueError('Directorio raíz o metadatos inválidos')
    if not all(struct.unpack_from('<3Q', datos, 72)):
        raise ValueError('Archivo sin teselas')
    interna, teselas, tipo, zmin, zmax = datos[97:102]
    if interna not in (1, 2) or teselas not in (1, 2) or tipo != 1 or not 0 <= zmin <= 20 or not zmin <= zmax <= 22:
        raise ValueError('Se requieren teselas MVT compatibles')
    o, s, e, n = (v / 1e7 for v in struct.unpack_from('<4i', datos, 102))
    if not (-76.7 <= o < e <= -76.4 and 3.2 <= s < n <= 3.6 and e-o <= 0.08 and n-s <= 0.08):
        raise ValueError('Cobertura fuera de la región local esperada')
    meta = datos[partes[2]:partes[2]+partes[3]]
    if interna == 2:
        with gzip.GzipFile(fileobj=io.BytesIO(meta)) as f:
            meta = f.read(MAX_META+1)
    if len(meta) > MAX_META:
        raise ValueError('Metadatos demasiado grandes')
    ids = {c['id'] for c in json.loads(meta)['vector_layers']}
    if not {'campus_edificios', 'campus_vias'} <= ids <= CAPAS:
        raise ValueError(f'Capas incompatibles: {ids}')
    return {'bounds': [o, s, e, n], 'zoom': [zmin, zmax], 'capas': sorted(ids)}


def publicar(destino, contenido):
    with tempfile.NamedTemporaryFile(dir=destino.parent, delete=False) as f:
        temporal = Path(f.name)
        f.write(contenido)
    try:
        temporal.replace(destino)
    finally:
        temporal.unlink(missing_ok=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('archivo', type=Path)
    parser.add_argument('--fuente', required=True, help='URL y fecha del extracto OSM revisado')
    parser.add_argument('--fuente-zonas', help='Referencia documental, fecha y licencia de los polígonos A–E')
    parser.add_argument('--salida', type=Path, default=Path(__file__).resolve().parents[2] / 'app/src/main/assets/mapa-campus')
    args = parser.parse_args()
    if not args.fuente.strip():
        parser.error('Se requiere procedencia documental')
    with args.archivo.open('rb') as f:
        datos = f.read(MAX_BYTES + 1)
    info = validar(datos)
    if 'campus_zonas' in info['capas'] and not (args.fuente_zonas or '').strip():
        parser.error('campus_zonas exige procedencia y licencia documentadas')
    if 'campus_zonas' in info['capas']:
        info['fuente_zonas'] = args.fuente_zonas
    sha = hashlib.sha256(datos).hexdigest()
    args.salida.mkdir(parents=True, exist_ok=True)
    publicar(args.salida / 'campus.pmtiles', datos)
    publicar(args.salida / 'campus.sha256', (sha+'\n').encode())
    info.update(sha256=sha, bytes=len(datos), fuente=args.fuente, licencia='ODbL 1.0', atribucion='© OpenStreetMap contributors')
    publicar(args.salida / 'procedencia.json', (json.dumps(info, ensure_ascii=False, indent=2)+'\n').encode())
    print(json.dumps(info, ensure_ascii=False))


if __name__ == '__main__':
    main()
