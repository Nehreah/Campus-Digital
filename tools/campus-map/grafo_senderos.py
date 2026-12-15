#!/usr/bin/env python3
"""Construye GeoJSON peatonal a partir de un extracto OSM JSON revisado, sin red."""
import argparse
import hashlib
import json
import math
from pathlib import Path

from publicar import publicar

PEATONAL = {'footway', 'pedestrian', 'path', 'steps', 'living_street', 'track'}
CALZADA = {'residential', 'service', 'unclassified', 'tertiary', 'secondary', 'primary', 'cycleway', 'bridleway'}
PERMITIDO = {'yes', 'designated', 'permissive'}
MAX_ENTRADA = 32 * 1024 * 1024
MAX_SALIDA = 8 * 1024 * 1024


def leer(ruta):
    with ruta.open('rb') as f:
        raw = f.read(MAX_ENTRADA + 1)
    if len(raw) > MAX_ENTRADA:
        raise ValueError('Archivo demasiado grande')
    return json.loads(raw), hashlib.sha256(raw).hexdigest()


def limites(b):
    if len(b) != 4 or not all(math.isfinite(x) for x in b):
        raise ValueError('Cobertura inválida')
    o, s, e, n = b
    if not (-76.7 <= o < e <= -76.4 and 3.2 <= s < n <= 3.6 and e-o <= .08 and n-s <= .08):
        raise ValueError('Cobertura local inválida')
    return b


def dentro(p, b):
    return b[0] <= p[0] <= b[2] and b[1] <= p[1] <= b[3]


def acceso(t):
    if any(k.endswith(':conditional') and k.split(':')[0] in {'access', 'foot', 'oneway'} for k in t):
        return False
    if t.get('access') in ('private','no','customers') or t.get('locked') == 'yes': return False
    if t.get('foot') is not None:
        return t['foot'] in PERMITIDO
    return t.get('access', 'yes') in PERMITIDO


def via_permitida(t):
    h = t.get('highway')
    return (acceso(t) and t.get('area') != 'yes' and t.get('indoor') != 'yes'
            and not any(k in t for k in ('construction', 'proposed', 'disused', 'abandoned'))
            and t.get('ford') in (None, 'no')
            and (h in PEATONAL or h in CALZADA and t.get('foot') in PERMITIDO))


def nodo_permitido(t):
    return acceso(t) and t.get('ford') in (None, 'no') and (
        t.get('barrier') in (None, 'no') or
        t.get('barrier') in {'gate', 'lift_gate', 'bollard', 'cycle_barrier', 'kissing_gate'}
        and t.get('foot') in PERMITIDO and t.get('locked', 'no') == 'no')


def direccion(t):
    # No se deduce una restricción peatonal a partir del sentido vehicular.
    v = t.get('oneway:foot', 'no')
    if v in ('yes', '1', 'true'): return 'ida'
    if v == '-1': return 'vuelta'
    if v in ('no', '0', 'false'): return 'ambos'
    raise ValueError('oneway:foot no reconocido')


def distancia(a, b):
    lon1, lat1 = map(math.radians, a)
    lon2, lat2 = map(math.radians, b)
    h = math.sin((lat2-lat1)/2)**2 + math.cos(lat1)*math.cos(lat2)*math.sin((lon2-lon1)/2)**2
    return 6371008.8 * 2 * math.asin(min(1, math.sqrt(h)))


def conectar(nodos, aristas, permitir_discontinuidades=False):
    """Requiere conectividad dirigida en ambos sentidos desde un nodo raíz."""
    ida = {n: set() for n in nodos}
    vuelta = {n: set() for n in nodos}
    for a in aristas:
        u, v, d = (a[k] for k in ('desde', 'hasta', 'direccion'))
        if d in ('ida', 'ambos'): ida[u].add(v); vuelta[v].add(u)
        if d in ('vuelta', 'ambos'): ida[v].add(u); vuelta[u].add(v)
    def visitar(g):
        vistos = set(); pendientes = [min(g)]
        while pendientes:
            n = pendientes.pop()
            if n not in vistos:
                vistos.add(n); pendientes.extend(g[n] - vistos)
        return len(vistos)
    alcanzados = visitar(ida), visitar(vuelta)
    conexo = min(alcanzados) == len(nodos)
    if not conexo and not permitir_discontinuidades:
        raise ValueError(f'Grafo no fuertemente conexo: {len(nodos)} nodos, alcanzables ida/vuelta {alcanzados}; revisar fuente, no inventar enlaces')
    return conexo


def construir(osm, bbox, correcciones=None, permitir_discontinuidades=False, relacion=None):
    limites(bbox)
    if not isinstance(osm.get('elements'), list):
        raise ValueError('Se requiere OSM JSON con elements y referencias de nodos')
    nodos, vias = {}, {}
    for el in osm['elements']:
        tipo = el.get('type')
        if tipo not in ('node', 'way'): continue
        ident = el.get('id')
        if type(ident) is not int or ident <= 0: raise ValueError('ID OSM inválido')
        destino = nodos if tipo == 'node' else vias
        if ident in destino: raise ValueError(f'ID duplicado: {tipo}/{ident}')
        if tipo == 'node':
            p = [el['lon'], el['lat']]
            if not all(type(x) in (float, int) and math.isfinite(x) for x in p) or not (-180 <= p[0] <= 180 and -90 <= p[1] <= 90):
                raise ValueError('Coordenada inválida')
            destino[ident] = (p, el.get('tags', {}))
        else: destino[ident] = el
    perimetro = None
    if relacion is not None:
        from perimetro_campus import anillo_campus, segmento_dentro
        perimetro = anillo_campus(osm,relacion)
    aristas = {}
    for wid, via in sorted(vias.items()):
        t = via.get('tags', {})
        if not via_permitida(t): continue
        refs = via.get('nodes', [])
        if len(refs) < 2 or any(type(n) is not int or n not in nodos for n in refs):
            raise ValueError(f'Vía {wid}: faltan nodos de la geometría original')
        d = direccion(t)
        for i, (u, v) in enumerate(zip(refs, refs[1:])):
            a, ta = nodos[u]; b, tb = nodos[v]
            if not (dentro(a, bbox) and dentro(b, bbox) and nodo_permitido(ta) and nodo_permitido(tb)): continue
            if u == v or a == b: continue
            if perimetro is not None and not segmento_dentro(a,b,perimetro): continue
            clave = f'osm:{wid}:{i}'
            aristas[clave] = {'desde': str(u), 'hasta': str(v), 'direccion': d,
                             'metros': round(distancia(a, b), 3), 'osm_way': wid,
                             'tipo': t['highway'], 'superficie': t.get('surface'),
                             'silla_ruedas': t.get('wheelchair', 'unknown'),
                             'escaleras': t['highway'] == 'steps',
                             'capa': t.get('layer'), 'puente': t.get('bridge'), 'tunel': t.get('tunnel')}
            if aristas[clave]['metros'] <= 0: del aristas[clave]
    # La revisión manual solo excluye tramos concretos documentados, nunca crea atajos.
    if correcciones is not None:
        if set(correcciones) != {'excluir'} or not isinstance(correcciones['excluir'], list):
            raise ValueError('Correcciones: se espera exclusivamente excluir[]')
        for c in correcciones['excluir']:
            if set(c) != {'id', 'motivo', 'fuente'} or not all(isinstance(c[k], str) and c[k].strip() for k in c):
                raise ValueError('Corrección sin ID, motivo o fuente')
            if c['id'] not in aristas: raise ValueError('Corrección duplicada o tramo inexistente: '+c['id'])
            del aristas[c['id']]
    usados = {a[k] for a in aristas.values() for k in ('desde', 'hasta')}
    if not usados: raise ValueError('No hay tramos peatonales admitidos en la cobertura')
    conexo = conectar(usados, aristas.values(), permitir_discontinuidades)
    features = [{'type': 'Feature', 'id': 'n:'+n,
                 'geometry': {'type': 'Point', 'coordinates': nodos[int(n)][0]},
                 'properties': {'clase': 'nodo', 'id': n}} for n in sorted(usados)]
    for clave, a in sorted(aristas.items()):
        features.append({'type': 'Feature', 'id': clave,
                         'geometry': {'type': 'LineString', 'coordinates': [nodos[int(a[k])][0] for k in ('desde', 'hasta')]},
                         'properties': dict(a, clase='tramo')})
    return {'type': 'FeatureCollection', 'bbox': bbox, 'features': features,
            'campus_graph': {'version': 1, 'nodos': len(usados), 'tramos': len(aristas), 'conexo_dirigido': conexo}}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('osm', type=Path)
    p.add_argument('--bbox', nargs=4, type=float, required=True, metavar=('O', 'S', 'E', 'N'))
    p.add_argument('--fuente', required=True, help='URL, fecha y procedencia del extracto revisado')
    p.add_argument('--correcciones', type=Path)
    p.add_argument('--relacion-campus',type=int,help='Limitar todos los segmentos a la relación OSM revisada')
    p.add_argument('--permitir-discontinuidades', action='store_true', help='Solo tras revisar la fuente: conserva los componentes y direcciones reales sin unirlos')
    p.add_argument('--salida', type=Path, default=Path(__file__).resolve().parents[2] / 'content/campus/geo/senderos.geojson')
    args = p.parse_args()
    try:
        if not args.fuente.strip(): raise ValueError('Falta procedencia')
        osm, sha = leer(args.osm)
        corr, corr_sha = leer(args.correcciones) if args.correcciones else (None, None)
        grafo = construir(osm, args.bbox, corr, args.permitir_discontinuidades, args.relacion_campus)
        if args.relacion_campus is not None: grafo["campus_graph"]["relacion_osm"] = args.relacion_campus
        grafo['campus_graph'].update(fuente=args.fuente, osm_sha256=sha, correcciones_sha256=corr_sha,
                                    licencia='ODbL 1.0', atribucion='© OpenStreetMap contributors')
        raw = (json.dumps(grafo, ensure_ascii=False, sort_keys=True, separators=(',', ':'), allow_nan=False)+'\n').encode()
        if len(raw) > MAX_SALIDA: raise ValueError('Grafo excede el límite provisional de 8 MiB')
        args.salida.parent.mkdir(parents=True, exist_ok=True)
        publicar(args.salida, raw)
        print(json.dumps(grafo['campus_graph'], ensure_ascii=False))
    except (ValueError, KeyError, TypeError, OSError) as e:
        p.error(str(e))


if __name__ == '__main__':
    main()
