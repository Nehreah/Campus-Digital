#!/usr/bin/env python3
"""Exporta geometría de vías OSM reales a las capas vectoriales de Campus.
No construye geometrías de relaciones multipolígono ni valida transitabilidad.
"""
import argparse
import json
import math
from pathlib import Path
from grafo_senderos import leer, limites
from preparar import publicar


def exportar(osm, bbox):
    oeste, sur, este, norte = limites(bbox)
    nodos = {}
    vias = []
    for el in osm['elements']:
        if el.get('type') == 'node':
            ident = el['id']
            p = [el['lon'], el['lat']]
            if ident in nodos or not all(type(v) in (float, int) and math.isfinite(v) for v in p):
                raise ValueError('Nodo duplicado o inválido')
            if not (-180 <= p[0] <= 180 and -90 <= p[1] <= 90):
                raise ValueError('Coordenada fuera de WGS84')
            nodos[ident] = p
        elif el.get('type') == 'way':
            vias.append(el)
    capas = {n: [] for n in ('campus_edificios', 'campus_vias', 'campus_areas', 'campus_agua')}
    vistos = set()
    for via in vias:
        ident, t = via['id'], via.get('tags', {})
        if ident in vistos:
            raise ValueError('Vía OSM duplicada')
        vistos.add(ident)
        if any(k in t for k in ('construction', 'proposed', 'abandoned', 'disused')):
            continue
        refs = via.get('nodes', [])
        cerrada = len(refs) >= 4 and refs[0] == refs[-1] and len(set(refs)) >= 3
        edificio = t.get('building') not in (None, 'no', 'construction', 'proposed')
        agua = t.get('natural') == 'water' or t.get('waterway') == 'riverbank'
        area = t.get('landuse') in {'grass', 'forest', 'meadow', 'recreation_ground'} or t.get('leisure') in {'park', 'garden', 'pitch'} or t.get('natural') in {'wood', 'grassland'}
        if cerrada and edificio:
            capa = 'campus_edificios'
        elif cerrada and agua:
            capa = 'campus_agua'
        elif cerrada and area:
            capa = 'campus_areas'
        elif t.get('highway') and t.get('highway') not in {'construction', 'proposed', 'abandoned', 'disused'} and t.get('area') != 'yes':
            capa = 'campus_vias'
        else:
            continue
        if len(refs) < 2 or any(ref not in nodos for ref in refs):
            raise ValueError(f'Geometría incompleta: way/{ident}; descargar nodos completos')
        coords = [nodos[n] for n in refs]
        if max(p[0] for p in coords) < oeste or min(p[0] for p in coords) > este or max(p[1] for p in coords) < sur or min(p[1] for p in coords) > norte:
            continue
        linea = capa == 'campus_vias'
        capas[capa].append({
            'type':'Feature', 'properties': {'osm_way': str(ident), **{k:t[k] for k in ('name','highway','building','access','foot') if k in t}},
            'geometry': {'type':'LineString' if linea else 'Polygon', 'coordinates':coords if linea else [coords]}
        })
    for n in ('campus_edificios', 'campus_vias'):
        if not capas[n]:
            raise ValueError('No hay geometría real para ' + n)
    return capas


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('osm', type=Path)
    p.add_argument('--bbox', nargs=4, required=True, type=float, metavar=('O','S','E','N'))
    p.add_argument('--salida', type=Path, required=True)
    args = p.parse_args()
    try:
        fuente, _ = leer(args.osm)
        capas = exportar(fuente, args.bbox)
        args.salida.mkdir(parents=True, exist_ok=True)
        for nombre, features in capas.items():
            destino = args.salida / (nombre+'.geojson')
            publicar(destino, json.dumps({'type':'FeatureCollection','features':features}, ensure_ascii=False, separators=(',',':'), allow_nan=False).encode())
        print(json.dumps({n:len(f) for n,f in capas.items()}))
    except (ValueError, KeyError, TypeError, OSError) as e:
        p.error(str(e))


if __name__ == '__main__':
    main()
