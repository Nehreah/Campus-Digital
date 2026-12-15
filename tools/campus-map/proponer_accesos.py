#!/usr/bin/env python3
"""Lista candidatos para revisión de accesos. No crea accesos.tsv ni los autoriza."""
import argparse
import csv
import json
from pathlib import Path
from generar_vector import cargar_osm

def candidatos(osm, grafo, codigos):
    conectados = {f['properties']['id'] for f in grafo['features'] if f['properties']['clase']=='nodo'}
    nodos = {str(n['id']):n for n in osm['elements'] if n.get('type')=='node'}
    edificios={}
    for v in osm['elements']:
        t=v.get('tags',{})
        ref=t.get('ref','').strip()
        if v.get('type')=='way' and t.get('building') not in (None,'no') and ref in codigos:
            for n in v.get('nodes',[]):
                edificios.setdefault(str(n),set()).add(ref)
    filas=[]
    for nid in sorted(conectados):
        n=nodos.get(nid)
        if n is None: raise ValueError('El nodo de grafo no existe en el extracto original')
        t=n.get('tags',{})
        entrada=t.get('entrance')
        if entrada not in (None,'no','exit') or t.get('barrier') in ('gate','lift_gate','kissing_gate'):
            refs=edificios.get(nid,set())
            filas.append({'nodo':nid,'codigo_candidato':next(iter(refs)) if len(refs)==1 else '',
                'nombre_osm':t.get('name',''),'tipo_osm':entrada or t.get('barrier',''),
                'latitud':n['lat'],'longitud':n['lon'],'estado':'PENDIENTE',
                'fuente':'https://www.openstreetmap.org/node/'+nid})
    return filas

def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('extracto',type=Path)
    p.add_argument('grafo',type=Path)
    p.add_argument('edificios',type=Path)
    p.add_argument('--salida',type=Path,required=True)
    a=p.parse_args()
    osm,digest=cargar_osm(a.extracto)
    g=json.loads(a.grafo.read_text())
    if g.get('campus_graph',{}).get('osm_sha256') != digest:
        p.error('El grafo no procede del mismo OSM normalizado')
    cat=json.loads(a.edificios.read_text())
    codigos={e['codigo'] for e in cat['edificios']}
    filas=candidatos(osm,g,codigos)
    a.salida.parent.mkdir(parents=True,exist_ok=True)
    # El TSV público sigue siendo independiente y exige revisión/documentación.
    campos=['nodo','codigo_candidato','nombre_osm','tipo_osm','latitud','longitud','estado','fuente']
    with a.salida.open('w',encoding='utf-8',newline='') as f:
        w=csv.DictWriter(f,fieldnames=campos);w.writeheader();w.writerows(filas)
    print(f'{len(filas)} candidatos sin verificar; no se ha publicado accesos.tsv')

if __name__=='__main__':
    main()
