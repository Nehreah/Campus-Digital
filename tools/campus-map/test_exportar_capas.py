import unittest
from exportar_capas import exportar


class ExportarCapasTest(unittest.TestCase):
    def setUp(self):
        self.bbox = [-76.54, 3.36, -76.52, 3.39]
        self.nodos = [
            {'type':'node','id':i,'lon':x,'lat':y}
            for i,(x,y) in enumerate([(-76.535,3.37),(-76.534,3.37),(-76.534,3.371)],1)
        ]
        self.edificio = {'type':'way','id':100,'nodes':[1,2,3,1],'tags':{'building':'yes'}}
        self.via = {'type':'way','id':101,'nodes':[1,2],'tags':{'highway':'footway'}}
    def test_exporta_geometria_original(self):
        c = exportar({'elements':self.nodos+[self.edificio,self.via]},self.bbox)
        self.assertEqual(c['campus_edificios'][0]['geometry']['type'],'Polygon')
        self.assertEqual(c['campus_vias'][0]['geometry']['coordinates'],[[-76.535,3.37],[-76.534,3.37]])
        self.assertEqual(c['campus_agua'],[])
    def test_no_inventa_nodo(self):
        with self.assertRaises(ValueError):
            exportar({'elements':self.nodos[:-1]+[self.edificio,self.via]},self.bbox)
    def test_no_publica_mapa_vacio(self):
        with self.assertRaises(ValueError):
            exportar({'elements':self.nodos+[self.edificio]},self.bbox)
