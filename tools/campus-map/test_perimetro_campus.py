import hashlib
import json
from collections import defaultdict
from pathlib import Path
import unittest
from perimetro_campus import anillo_campus, dentro_anillo, segmento_dentro
from grafo_senderos import acceso

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / 'app/src/main/assets/mapa-campus'
NORMAL = ROOT / 'content/campus/geo/produccion/osm_normalizado.json'

class PerimetroTest(unittest.TestCase):
    def test_concavidad(self):
        ring = [(0,0),(4,0),(4,4),(3,4),(3,1),(1,1),(1,4),(0,4),(0,0)]
        self.assertTrue(dentro_anillo((.5,3),ring))
        self.assertFalse(segmento_dentro((.5,3),(3.5,3),ring))
        self.assertTrue(segmento_dentro((.5,.5),(3.5,.5),ring))

    def test_reconstruccion(self):
        points = [(0,0),(1,0),(1,1),(0,1)]
        elements = [dict(type='node',id=i,lon=x,lat=y) for i,(x,y) in enumerate(points)]
        elements += [dict(type='way',id=10+i,nodes=v) for i,v in enumerate([[0,1],[2,1],[3,2],[0,3]])]
        elements += [dict(type='relation',id=6119670,tags={'type':'multipolygon'},members=[dict(type='way',role='outer',ref=i) for i in [10,12,11,13]])]
        self.assertEqual(anillo_campus({'elements':elements}), points+[points[0]])

    def test_datos_produccion(self):
        raw=(ASSETS/'campus.vector.json').read_bytes()
        self.assertEqual(hashlib.sha256(raw).hexdigest(),(ASSETS/'campus.vector.sha256').read_text().strip())
        mapa=json.loads(raw)
        limite=mapa['perimetro_osm']
        coords=limite['p']; escala=limite['escala']
        ring=[(x/escala,y/escala) for x,y in zip(coords[::2],coords[1::2])]
        osm=json.loads(NORMAL.read_bytes())
        self.assertEqual(ring,anillo_campus(osm))
        self.assertEqual(hashlib.sha256(NORMAL.read_bytes()).hexdigest(),mapa['osm_normalizado_sha256'])
        gr=(ASSETS/'senderos.geojson').read_bytes()
        grafo=json.loads(gr)
        mani=json.loads((ASSETS/'rutas.manifiesto.json').read_bytes())
        self.assertEqual(hashlib.sha256(gr).hexdigest(),mani['grafo_sha256'])
        self.assertEqual(mapa['osm_normalizado_sha256'],grafo['campus_graph']['osm_sha256'])
        self.assertFalse(mani['accesos_revisados'])
        self.assertFalse((ASSETS/'accesos.tsv').exists())
        nodes={f['properties']['id']:tuple(f['geometry']['coordinates']) for f in grafo['features'] if f['geometry']['type']=='Point'}
        self.assertTrue(all(dentro_anillo(p,ring) for p in nodes.values()))
        edges=[f for f in grafo['features'] if f['geometry']['type']=='LineString']
        self.assertEqual(len(nodes),grafo['campus_graph']['nodos'])
        self.assertEqual(len(edges),grafo['campus_graph']['tramos'])
        adjacency=defaultdict(set)
        for f in edges:
            p=f['properties']; a,b=p['desde'],p['hasta']
            self.assertTrue(segmento_dentro(nodes[a],nodes[b],ring))
            self.assertEqual([nodes[a],nodes[b]],[tuple(x) for x in f['geometry']['coordinates']])
            adjacency[a].add(b); adjacency[b].add(a)
        visited=set(); sizes=[]
        for node in nodes:
            if node in visited: continue
            pending=[node]; count=0
            while pending:
                n=pending.pop()
                if n in visited: continue
                visited.add(n); count+=1; pending.extend(adjacency[n]-visited)
            sizes.append(count)
        self.assertGreater(max(sizes),1)
        self.assertEqual(sum(sizes),len(nodes))
        self.assertFalse(grafo['campus_graph']['conexo_dirigido'])

if __name__=='__main__': unittest.main()
