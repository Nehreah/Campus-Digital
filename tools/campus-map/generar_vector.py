#!/usr/bin/env python3
"""Convierte un extracto OSM XML/JSON en un plano vectorial local, sin red ni teselas."""
import argparse
import hashlib
import json
import math
import xml.etree.ElementTree as ET
from pathlib import Path
from exportar_capas import exportar
from grafo_senderos import limites
from publicar import publicar

MAX_RAW = 32 * 1024 * 1024
MAX_MAPA = 4 * 1024 * 1024
MAX_PUNTOS = 160_000
CAPAS = ('campus_areas','campus_agua','campus_vias','campus_edificios')

def cargar_osm(ruta):
    with ruta.open('rb') as f:
        raw = f.read(MAX_RAW+1)
    if not raw or len(raw) > MAX_RAW:
        raise ValueError('Extracto vacío o demasiado grande')
    if raw.lstrip().startswith(b'{'):
        osm = json.loads(raw)
    else:
        if b'<!DOCTYPE' in raw.upper() or b'<!ENTITY' in raw.upper():
            raise ValueError('No se admiten declaraciones XML externas')
        root = ET.fromstring(raw)
        if root.tag != 'osm':
            raise ValueError('Se requiere un extracto OSM XML')
        elementos = []
        for el in root:
            if el.tag not in ('node','way','relation'):
                continue
            obj = {'type':el.tag,'id':int(el.attrib['id']),
                   'tags':{t.attrib['k']:t.attrib['v'] for t in el.findall('tag')}}
            if el.tag == 'node':
                obj.update(lat=float(el.attrib['lat']),lon=float(el.attrib['lon']))
            elif el.tag == 'way':
                obj['nodes'] = [int(n.attrib['ref']) for n in el.findall('nd')]
            else:
                obj['members'] = [{'type':m.attrib['type'],'ref':int(m.attrib['ref']),'role':m.attrib['role']} for m in el.findall('member')]
            elementos.append(obj)
        osm = {'elements':elementos}
    if not isinstance(osm.get('elements'),list) or not osm['elements']:
        raise ValueError('Extracto sin elementos')
    return osm,hashlib.sha256(raw).hexdigest()

def recortar_linea(coords,b):
    # Liang–Barsky: intersecciones con el recorte, nunca conexiones entre tramos separados.
    o,s,e,n=b
    partes=[]
    actual=[]
    for a,z in zip(coords,coords[1:]):
        dx,dy=z[0]-a[0],z[1]-a[1]; lo,hi=0.,1.
        for p,q in ((-dx,a[0]-o),(dx,e-a[0]),(-dy,a[1]-s),(dy,n-a[1])):
            if p==0:
                if q<0: lo,hi=1.,0.;break
            elif p<0: lo=max(lo,q/p)
            else: hi=min(hi,q/p)
        if lo>hi:
            if len(actual)>1: partes.append(actual)
            actual=[];continue
        x=[a[0]+lo*dx,a[1]+lo*dy];y=[a[0]+hi*dx,a[1]+hi*dy]
        if actual and any(abs(k-l)>1e-10 for k,l in zip(actual[-1],x)):
            if len(actual)>1: partes.append(actual)
            actual=[]
        if not actual: actual=[x]
        actual.append(y)
        if hi<1:
            if len(actual)>1: partes.append(actual)
            actual=[]
    if len(actual)>1: partes.append(actual)
    return partes

def recortar_poligono(coords,b):
    # Las geometrías simples completamente interiores se preservan.
    # Se omiten polígonos que cruzan el borde para no unir lóbulos desconectados.
    o,s,e,n=b
    return coords if all(o<=x<=e and s<=y<=n for x,y in coords) else []

def cuantizar(coords,b):
    o,s,e,n=b
    puntos=[]
    for x,y in coords:
        p=(round(min(e,max(o,x))*1e6),round(min(n,max(s,y))*1e6))
        if not puntos or puntos[-1]!=p: puntos.append(p)
    return puntos

def normalizado(osm):
    return json.dumps(osm,ensure_ascii=False,separators=(',',':'),allow_nan=False).encode()

def generar(osm,bbox,fuente,sha,relacion=None):
    bbox=limites(bbox)
    if not fuente.strip() or len(fuente)>1000 or len(sha)!=64:
        raise ValueError('Procedencia inválida')
    capas=exportar(osm,bbox)
    elementos=[]
    total=0
    for tipo in CAPAS:
        for feature in capas[tipo]:
            geo=feature['geometry']
            if geo['type']=='LineString':
                partes=recortar_linea(geo['coordinates'],bbox)
            else:
                partes=[recortar_poligono(geo['coordinates'][0],bbox)]
            for parte in partes:
                pts=cuantizar(parte,bbox)
                if tipo=='campus_vias':
                    if len(pts)<2: continue
                elif len(pts)<4 or pts[0]!=pts[-1] or len(set(pts))<3:
                    continue
                total+=len(pts)
                el={'capa':tipo,'p':[v for pt in pts for v in pt]}
                if tipo=='campus_vias':
                    highway=feature['properties'].get('highway')
                    el['estilo']='escaleras' if highway=='steps' else 'sendero' if highway in {'footway','path','pedestrian','cycleway','bridleway'} else 'vehicular'
                elementos.append(el)
    if total>MAX_PUNTOS or len(elementos)>20_000:
        raise ValueError('Plano demasiado complejo para el motor local')
    if not {'campus_vias','campus_edificios'} <= {el['capa'] for el in elementos}:
        raise ValueError('El plano debe contener vías y edificios reales')
    resultado = {'version':1,'bbox':[round(x*1e6) for x in bbox],'escala':1000000,
            'fuente':fuente,'osm_sha256':sha,'osm_normalizado_sha256':hashlib.sha256(normalizado(osm)).hexdigest(),'licencia':'ODbL 1.0',
            'atribucion':'© OpenStreetMap contributors','elementos':elementos}
    if relacion is not None:
        from perimetro_campus import anillo_campus
        anillo=anillo_campus(osm,relacion)
        if not all(bbox[0]<=x<=bbox[2] and bbox[1]<=y<=bbox[3] for x,y in anillo): raise ValueError('Perímetro fuera de cobertura')
        resultado['perimetro_osm']={'relacion':relacion,'escala':10000000,'p':[round(v*1e7) for pt in anillo for v in pt]}
    return resultado

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('extracto',type=Path)
    p.add_argument('--bbox',nargs=4,type=float,required=True,metavar=('O','S','E','N'))
    p.add_argument('--fuente',required=True,help='URL y fecha real de extracción')
    p.add_argument('--salida',type=Path,default=Path(__file__).resolve().parents[2]/'app/src/main/assets/mapa-campus')
    p.add_argument('--relacion-campus',type=int,help='Relación OSM completa que delimita el campus')
    p.add_argument('--osm-json',type=Path,help='Guardar también OSM JSON normalizado para grafo_senderos.py')
    a=p.parse_args()
    try:
        osm,sha=cargar_osm(a.extracto)
        mapa=generar(osm,a.bbox,a.fuente,sha,a.relacion_campus)
        raw=json.dumps(mapa,ensure_ascii=False,separators=(',',':'),allow_nan=False).encode()
        if len(raw)>MAX_MAPA: raise ValueError('Mapa supera 4 MiB')
        a.salida.mkdir(parents=True,exist_ok=True)
        publicar(a.salida/'campus.vector.json',raw)
        publicar(a.salida/'campus.vector.sha256',(hashlib.sha256(raw).hexdigest()+'\n').encode())
        if a.osm_json:
            a.osm_json.parent.mkdir(parents=True,exist_ok=True)
            publicar(a.osm_json,normalizado(osm))
        print(f"Plano: {len(mapa['elementos'])} elementos, {len(raw)} bytes; OSM {sha}")
    except (ValueError,KeyError,TypeError,OSError,ET.ParseError) as e:
        p.error(str(e))

if __name__=='__main__':
    main()
