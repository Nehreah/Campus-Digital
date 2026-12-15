import tempfile
import unittest
from pathlib import Path
from generar_vector import cargar_osm, generar, recortar_linea

class VectorTest(unittest.TestCase):
    bbox=[-76.54,3.36,-76.52,3.39]
    def test_osm_xml_y_geometria(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'extracto.osm'
            p.write_text('<osm version="0.6"><node id="1" lon="-76.535" lat="3.37"/><node id="2" lon="-76.534" lat="3.37"/><node id="3" lon="-76.534" lat="3.371"/><way id="1"><nd ref="1"/><nd ref="2"/><nd ref="3"/><nd ref="1"/><tag k="building" v="yes"/></way><way id="2"><nd ref="1"/><nd ref="2"/><tag k="highway" v="footway"/></way></osm>')
            osm,sha=cargar_osm(p)
            mapa=generar(osm,self.bbox,'extracto sintético de prueba',sha)
            self.assertEqual(mapa['bbox'],[-76540000,3360000,-76520000,3390000])
            self.assertEqual(mapa['elementos'][0]['p'],[-76535000,3370000,-76534000,3370000])
            self.assertEqual(len(mapa['elementos']),2)
            self.assertEqual(mapa['elementos'][0]['estilo'],'sendero')
            self.assertNotIn('estilo',mapa['elementos'][1])
    def test_recorte_linea_sin_conexiones_ficticias(self):
        b=[0,0,10,10]
        l=recortar_linea([[2,2],[12,2],[12,8],[2,8]],b)
        self.assertEqual(l,[[[2.0,2.0],[10.0,2.0]],[[10.0,8.0],[2.0,8.0]]])
    def test_xml_no_admite_dtd(self):
        with tempfile.TemporaryDirectory() as d:
            p=Path(d)/'x.osm';p.write_text('<!DOCTYPE osm><osm/>')
            with self.assertRaises(ValueError): cargar_osm(p)
