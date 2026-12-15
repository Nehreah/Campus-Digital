"""Reconstruye el anillo exterior del campus únicamente por identidad de nodos OSM."""
import math

RELACION_MELENDEZ = 6119670

def anillo_campus(osm, relacion=RELACION_MELENDEZ):
    nodos={x['id']:(x['lon'],x['lat']) for x in osm['elements'] if x['type']=='node'}
    vias={x['id']:x['nodes'] for x in osm['elements'] if x['type']=='way'}
    rs=[x for x in osm['elements'] if x['type']=='relation' and x['id']==relacion]
    if len(rs)!=1: raise ValueError('Falta relación OSM del campus')
    r=rs[0]
    if r.get('tags',{}).get('type')!='multipolygon': raise ValueError('Relación no multipolígono')
    miembros=r['members']
    if not miembros or any(x['type']!='way' or x['role']!='outer' or x['ref'] not in vias for x in miembros):
        raise ValueError('Perímetro incompleto o con anillos internos no admitidos')
    pendientes=[list(vias[x['ref']]) for x in miembros]
    anillo=pendientes.pop(0)
    while pendientes:
        candidatos=[(i,v if v[0]==anillo[-1] else list(reversed(v)))
                    for i,v in enumerate(pendientes) if anillo[-1] in (v[0],v[-1])]
        if len(candidatos)!=1: raise ValueError('No puede formarse anillo exterior único sin inventar enlaces')
        i,v=candidatos[0];anillo.extend(v[1:]);pendientes.pop(i)
    if anillo[0]!=anillo[-1] or len(set(anillo[:-1]))!=len(anillo)-1 or len(anillo)<4:
        raise ValueError('Perímetro abierto o repetido')
    return [nodos[n] for n in anillo]

def cruz(a,b):
    return a[0]*b[1]-a[1]*b[0]

def dentro_anillo(p,anillo):
    x,y=p; dentro=False
    for a,b in zip(anillo,anillo[1:]):
        dx,dy=b[0]-a[0],b[1]-a[1]
        # El límite pertenece al campus, sin ampliar la cobertura.
        if abs(cruz((x-a[0],y-a[1]),(dx,dy)))<=1e-14 and min(a[0],b[0])-1e-10<=x<=max(a[0],b[0])+1e-10 and min(a[1],b[1])-1e-10<=y<=max(a[1],b[1])+1e-10:
            return True
        if (a[1]>y)!=(b[1]>y) and x<a[0]+(y-a[1])*dx/dy:
            dentro=not dentro
    return dentro

def segmento_dentro(a,b,anillo):
    if not dentro_anillo(a,anillo) or not dentro_anillo(b,anillo): return False
    r=(b[0]-a[0],b[1]-a[1]); cortes=[0.,1.]
    for c,d in zip(anillo,anillo[1:]):
        s=(d[0]-c[0],d[1]-c[1]); q=(c[0]-a[0],c[1]-a[1])
        den=cruz(r,s)
        if abs(den)<1e-18: continue
        t,u=cruz(q,s)/den,cruz(q,r)/den
        if 0<t<1 and 0<=u<=1: cortes.append(t)
    cortes.sort()
    return all(dentro_anillo((a[0]+(lo+hi)*r[0]/2,a[1]+(lo+hi)*r[1]/2),anillo)
               for lo,hi in zip(cortes,cortes[1:]))
