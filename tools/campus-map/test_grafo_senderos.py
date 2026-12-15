import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path
from grafo_senderos import construir, distancia

B = [-76.54, 3.35, -76.52, 3.37]


def nodo(i, x, y=0, **tags):
    return dict(type='node', id=i, lon=-76.53+x*.0001, lat=3.36+y*.0001, tags=tags)


def via(i, refs, **tags):
    return dict(type='way', id=i, nodes=refs, tags={'highway': 'footway', **tags})


def grafo(*elementos, correcciones=None):
    return construir({'elements': list(elementos)}, B, correcciones)


def tramos(g):
    return [f for f in g['features'] if f['properties']['clase'] == 'tramo']


class GrafoTest(unittest.TestCase):
    def test_distancia_y_topologia(self):
        g = grafo(nodo(1, 0), nodo(2, 1), nodo(3, 1, 1), via(10, [1, 2]), via(11, [2, 3]))
        self.assertEqual(g['campus_graph']['nodos'], 3)
        self.assertEqual(len(tramos(g)), 2)
        self.assertAlmostEqual(tramos(g)[0]['properties']['metros'], 11.1, delta=.1)
        self.assertEqual(tramos(g)[0]['properties']['hasta'], '2')

    def test_cruce_sin_nodo_no_conecta(self):
        with self.assertRaisesRegex(ValueError, 'no fuertemente conexo'):
            grafo(nodo(1, -1), nodo(2, 1), nodo(3, 0, -1), nodo(4, 0, 1),
                  via(10, [1, 2]), via(11, [3, 4], bridge='yes'))

    def test_coordenadas_coincidentes_no_conectan(self):
        with self.assertRaisesRegex(ValueError, 'no fuertemente conexo'):
            grafo(nodo(1, 0), nodo(2, 1), nodo(3, 1), nodo(4, 2), via(10, [1, 2]), via(11, [3, 4]))

    def test_discontinuidades_explicitas_preservan_componentes(self):
        g=construir({'elements':[nodo(1,0),nodo(2,1),nodo(3,3),nodo(4,4),via(10,[1,2]),via(11,[3,4])]}, B, permitir_discontinuidades=True)
        self.assertFalse(g['campus_graph']['conexo_dirigido'])
        self.assertEqual({(t['properties']['desde'], t['properties']['hasta']) for t in tramos(g)}, {('1','2'),('3','4')})

    def test_restricciones(self):
        g = grafo(nodo(1, 0), nodo(2, 1), nodo(3, 2, barrier='gate'), nodo(4, 3),
                  via(10, [1, 2]), via(11, [2, 3]), via(12, [2, 4], foot='no'),
                  via(13, [2, 4], access='private'), via(14, [2, 4], **{'foot:conditional': 'yes @ (Mo-Fr)'}),
                  via(15, [2, 4], highway='service'), via(16, [2, 4], area='yes'))
        self.assertEqual([f['id'] for f in tramos(g)], ['osm:10:0'])

    def test_bruleway_requiere_permiso_peatonal_explicito(self):
        g = grafo(nodo(1,0), nodo(2,1), nodo(3,2), nodo(4,3), nodo(5,4),
                  via(10,[1,2],highway='bridleway',foot='yes'),
                  via(11,[2,3],highway='bridleway'),
                  via(12,[2,4],highway='bridleway',foot='no'),
                  via(13,[2,5],highway='bridleway',foot='yes',access='private'))
        self.assertEqual([f['id'] for f in tramos(g)], ['osm:10:0'])

    def test_sentidos(self):
        with self.assertRaisesRegex(ValueError, 'no fuertemente conexo'):
            grafo(nodo(1, 0), nodo(2, 1), via(10, [1, 2], **{'oneway:foot': 'yes'}))
        g = grafo(nodo(1, 0), nodo(2, 1), nodo(3, 1, 1), via(10, [1, 2], **{'oneway:foot': 'yes'}),
                  via(11, [2, 3], **{'oneway:foot': 'yes'}), via(12, [1, 3], **{'oneway:foot': '-1'}))
        self.assertEqual(tramos(g)[2]['properties']['direccion'], 'vuelta')

    def test_escaleras_y_accesibilidad_desconocida(self):
        g = grafo(nodo(1, 0), nodo(2, 1), via(10, [1, 2], highway='steps'))
        p = tramos(g)[0]['properties']
        self.assertTrue(p['escaleras']); self.assertEqual(p['silla_ruedas'], 'unknown')

    def test_nodo_ausente_y_duplicado(self):
        with self.assertRaisesRegex(ValueError, 'faltan nodos'):
            grafo(nodo(1, 0), via(10, [1, 2]))
        with self.assertRaisesRegex(ValueError, 'duplicado'):
            grafo(nodo(1, 0), nodo(1, 1))

    def test_correccion_documentada(self):
        els = [nodo(1, 0), nodo(2, 1), via(10, [1, 2]), via(11, [1, 2])]
        c = {'excluir': [{'id': 'osm:11:0', 'motivo': 'prueba', 'fuente': 'sintética'}]}
        self.assertEqual(len(tramos(grafo(*els, correcciones=c))), 1)
        c['excluir'][0]['fuente'] = ''
        with self.assertRaises(ValueError): grafo(*els, correcciones=c)

    def test_recorte_y_determinismo(self):
        els = [nodo(1, 0), nodo(2, 1), nodo(3, 500), via(10, [1, 2, 3])]
        self.assertEqual(grafo(*els), grafo(*reversed(els)))
        self.assertEqual(len(tramos(grafo(*els))), 1)

    def test_cli_publicacion_y_preservacion(self):
        script = Path(__file__).with_name('grafo_senderos.py')
        with tempfile.TemporaryDirectory() as tmp:
            fuente, salida = Path(tmp)/'osm.json', Path(tmp)/'senderos.geojson'
            fuente.write_text(json.dumps({'elements': [nodo(1, 0), nodo(2, 1), via(10, [1, 2])]}))
            args = [sys.executable, str(script), str(fuente), '--bbox', *map(str, B), '--fuente', 'fixture sintética', '--salida', str(salida)]
            self.assertEqual(subprocess.run(args, capture_output=True).returncode, 0)
            previo = salida.read_bytes()
            self.assertEqual(len(json.loads(previo)['campus_graph']['osm_sha256']), 64)
            fuente.write_text('{}')
            self.assertNotEqual(subprocess.run(args, capture_output=True).returncode, 0)
            self.assertEqual(salida.read_bytes(), previo)


if __name__ == '__main__': unittest.main()
