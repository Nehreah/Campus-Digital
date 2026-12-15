import copy,json,unittest
from revision_editorial import combinar, cargar, EDITORIAL

class RevisionEditorialTest(unittest.TestCase):
    def setUp(self):
        self.raw=(EDITORIAL/'catalogo_borrador.json').read_bytes(); self.base=json.loads(self.raw)
        self.capa=json.loads((EDITORIAL/'revision_17_07.json').read_text())
    def test_conserva_ids_y_alias(self):
        c=cargar(); self.assertEqual([x['id'] for x in c['acontecimientos']],[x['id'] for x in self.base['acontecimientos']]); self.assertEqual(c['alias'],self.base['alias'])
    def test_estados(self):
        c=cargar(); self.assertEqual(sum(a['revision']['estado']=='APROBADO' for a in c['afirmaciones']),4); self.assertEqual(sum(a['revision']['estado']=='RETENIDO' for a in c['afirmaciones']),4); self.assertEqual(len(c['fuentes']),47)
    def test_sin_cambios_fuera_de_alcance(self):
        c=cargar(); self.assertEqual([a for a in c['afirmaciones'] if a['acontecimientoId'] not in self.capa['alcance']],[a for a in self.base['afirmaciones'] if a['acontecimientoId'] not in self.capa['alcance']])
    def test_hash(self):
        with self.assertRaises(ValueError): combinar(self.base,self.capa,self.raw+b' ')
    def test_sin_evidencia(self):
        self.capa['evidencias']=[]
        with self.assertRaises(ValueError): combinar(self.base,self.capa,self.raw)
    def test_fecha_no_alterada(self):
        self.capa['acontecimientos'][0]['fecha']['inicio']['anio']=1946
        with self.assertRaises(ValueError): combinar(self.base,self.capa,self.raw)
    def test_no_publicable(self):
        self.capa['publicable']=True
        with self.assertRaises(ValueError): combinar(self.base,self.capa,self.raw)
    def test_duplicados(self):
        self.capa['evidencias'].append(copy.deepcopy(self.capa['evidencias'][0]))
        with self.assertRaises(ValueError): combinar(self.base,self.capa,self.raw)
