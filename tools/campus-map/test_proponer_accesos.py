import unittest
from proponer_accesos import candidatos

class CandidatosAccesoTest(unittest.TestCase):
    def test_solo_nodo_compartido_por_identidad(self):
        osm={'elements':[{'type':'node','id':1,'lon':-76.5,'lat':3.3,'tags':{'entrance':'yes'}},
                         {'type':'node','id':2,'lon':-76.5,'lat':3.3,'tags':{'entrance':'yes'}},
                         {'type':'way','id':3,'tags':{'building':'yes','ref':'D1'},'nodes':[1,5,6,1]}]}
        g={'features':[{'properties':{'clase':'nodo','id':'1'}},{'properties':{'clase':'nodo','id':'2'}}]}
        r=candidatos(osm,g,{'D1'})
        self.assertEqual(r[0]['codigo_candidato'],'D1')
        self.assertEqual(r[1]['codigo_candidato'],'')
        self.assertTrue(all(x['estado']=='PENDIENTE' for x in r))
