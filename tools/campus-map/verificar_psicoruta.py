"""Verificación independiente del TSV y del detalle. Solo requiere Python 3.10+."""
import csv
import hashlib
import heapq
import io
import math
import sqlite3
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[2]
BASE = ROOT / 'feature/campus/src/main'
DOCS = ROOT / 'docs/campus/psicoruta'
TSV = BASE / 'assets/psicoruta/melendez.tsv'
DB = DOCS / 'melendez-v1.mbtiles'
KOTLIN = BASE / 'kotlin/com/campusdigital/feature/campus/melendez'


def check(test, msg):
    if not test:
        raise ValueError(msg)


def borde(p, h):
    x, y = p
    dist = float('inf')
    interior = False
    for (a, b), (c, d) in zip(h, h[1:]):
        if (b > y) != (d > y) and x < (c-a)*(y-b)/(d-b)+a:
            interior = not interior
        u, v = c-a, d-b
        t = max(0, min(1, ((x-a)*u+(y-b)*v)/(u*u+v*v or 1)))
        dist = min(dist, math.hypot(x-a-t*u, y-b-t*v))
    return dist, interior


def dijkstra(adj, origen, prohibidos=()):
    best = {origen: 0}
    heap = [(0, origen)]
    parent = {}
    while heap:
        cost, u = heapq.heappop(heap)
        if cost != best[u]:
            continue
        for v, peso, _, _ in adj[u]:
            total = cost + peso
            if v not in prohibidos and total < best.get(v, math.inf):
                parent[v] = u
                best[v] = total
                heapq.heappush(heap, (total, v))
    return best, parent


def verificar():
    for source, archivo in [('Campus.kt', TSV), ('Paquete.kt', DB)]:
        sha = hashlib.sha256(archivo.read_bytes()).hexdigest()
        check(sha in (KOTLIN / source).read_text(), 'Huella distinta en ' + archivo.name)
    db = sqlite3.connect(DB.resolve().as_uri()+'?mode=ro&immutable=1', uri=True)
    try:
        check(db.execute('pragma integrity_check').fetchone()[0] == 'ok', 'SQLite inválido')
        counts = dict(db.execute('select zoom_level,count(*) from tiles group by zoom_level'))
        check(counts == {15:4,16:9,17:30,18:99,19:357}, 'Cobertura incompleta')
        for z, x, y, data in db.execute('select zoom_level,tile_column,tile_row,tile_data from tiles'):
            check(data.startswith(b'\x89PNG\r\n\x1a\n') and 0 <= y < 2**z and 0 <= x < 2**z, 'Tesela dañada')
    finally:
        db.close()
    puntos, aristas, puertas, edificios = [], [], [], {}
    for line in TSV.read_text().splitlines():
        t, *args = line.split('\t')
        if t == 'P':
            puntos.append(tuple(map(float,args)))
        elif t == 'R':
            aristas.append(tuple(map(int,args)))
        elif t == 'G':
            puertas.append((args[0],int(args[1])))
        elif t == 'B':
            codigo, nombre, nodo, poligono = args
            h = [tuple(map(float,p.split(','))) for p in poligono.split()]
            check(codigo not in edificios and h[0] == h[-1], codigo)
            edificios[codigo] = (int(nodo), h)
    check(list(map(len,[puntos,aristas,puertas,edificios])) == [2333,2391,5,70], 'Inventario inesperado')
    adj = [[] for _ in puntos]
    for u,v,s in aristas:
        check(0 <= u < len(puntos) and 0 <= v < len(puntos) and s in (0,1), 'Arista inválida')
        d = math.dist(puntos[u],puntos[v])
        peso = int(d*(1.8 if s else 1)*1000+.5)
        check(peso>0 and all(a[0]!=v for a in adj[u]), 'Arista duplicada o nula')
        adj[u].append((v,peso,d,s))
        adj[v].append((u,peso,d,s))
    check(puertas == [('Calle 13 · sur',169),('Calle 13 · norte',179),('Carrera 100',172),
                      ('Calle 16',109),('Carrera 86',53)], 'Revisar puntos de acceso')
    corta = [[(v,int(d*1000+.5),d,s) for v,_,d,s in vecinos] for vecinos in adj]
    cruces = set()
    lejanos = set()
    compartidos = set()
    for codigo,(n,h) in edificios.items():
        check(0<=n<len(puntos), 'Destino inválido')
        if borde(puntos[n], h)[0]>12:
            lejanos.add(codigo)
        if sum(j==n for j,_ in edificios.values())>1:
            compartidos.add(n)
        for i,p in enumerate(puntos):
            d,dentro = borde(p,h)
            if dentro and d>1:
                cruces.add((i,codigo))
    check(cruces == {(2187,'E20'),(2188,'E20')}, 'Revisar pasos dentro de edificios')
    check(len(compartidos)==6 and len(lejanos)==16, 'Revisar destinos')
    salida = io.StringIO()
    writer = csv.writer(salida, lineterminator='\n')
    writer.writerow(['porteria','destino','metros','servicio','desvio_E20','final_lejano','final_compartido','revision_codigo','coste_senderos_mm','distancia_min_mm'])
    afectados = sin_desvio = 0
    for i,(_,inicio) in enumerate(puertas):
        _,prev = dijkstra(adj,inicio)
        alternos,revisado = dijkstra(adj,inicio,{2187,2188})
        minimos, _ = dijkstra(corta,inicio,{2187,2188})
        for k,(destino,_) in edificios.items():
            check(0 < minimos[destino] <= alternos[destino], 'Coste inesperado en '+k)
            v = destino
            original = set()
            while v != inicio:
                original.add(v)
                v = prev[v]
            desvio = bool(original & {2187,2188})
            v = destino
            largo = 0
            servicio = cruce = False
            while v!=inicio:
                check(v in revisado, 'No hay ruta a '+k)
                u=revisado[v]
                _,_,d,s=next(t for t in adj[u] if t[0]==v)
                cruce |= v in (2187,2188)
                largo += d
                servicio |= bool(s)
                v=u
            check(0<largo<=3000, 'Distancia anómala')
            check(not cruce, "Ruta por E20")
            afectados+=int(desvio)
            sin_desvio+=int(destino not in alternos)
            writer.writerow([i,k,int(largo+.5),int(servicio),int(desvio),int(k in lejanos),
                             int(destino in compartidos),int(k in ('A2','C7')),alternos[destino],minimos[destino]])
    check(afectados==135 and sin_desvio==0, 'Revisar cruce E20')
    return salida.getvalue()


if __name__=='__main__':
    resultado = verificar()
    archivo = DOCS / 'rutas_referencia.csv'
    if sys.argv[1:] == ['--generar']:
        archivo.write_text(resultado, encoding='utf-8')
    else:
        check(archivo.read_text(encoding='utf-8')==resultado, 'Diferencias con la referencia revisada')
    print('499 teselas y 350 pares y 700 costes Dijkstra verificados. 135 desvíos al excluir los dos nodos de E20.')
