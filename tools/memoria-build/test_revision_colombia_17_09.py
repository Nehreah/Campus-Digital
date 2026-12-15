import copy,json,unittest
from revision_editorial import cargar_17_08,cargar_17_09,combinar,bytes_canonicos,EDITORIAL

class RevisionColombiaI(unittest.TestCase):
    def setUp(self):
        self.base=cargar_17_08()
        self.raw=bytes_canonicos(self.base)
        self.capa=json.loads((EDITORIAL/'revision_17_09.json').read_text())
    def combinar(self):
        return combinar(self.base,self.capa,self.raw,microfase='17.09')
    def test_cobertura(self):
        c=cargar_17_09(); co=[h for h in c['acontecimientos'] if h['territorio']=='COLOMBIA']
        self.assertEqual(len(co),15)
        self.assertEqual(sum(h['revision']['estado']=='APROBADO' for h in co),6)
        self.assertEqual(sum(h['revision']['estado']=='RETENIDO' for h in co),1)
        self.assertEqual(len(c['fuentes']),55)
    def test_identidad(self):
        c=self.combinar(); self.assertEqual(c['alias'],self.base['alias'])
        self.assertEqual([(h['id'],h['fecha']) for h in c['acontecimientos']],[(h['id'],h['fecha']) for h in self.base['acontecimientos']])
    def test_retenido(self):
        self.assertEqual(next(a for a in self.combinar()['afirmaciones'] if a['id']=='hito_007_fact')['revision']['estado'],'RETENIDO')
        self.assertEqual(sum(a['revision']['estado']=='RETENIDO' for a in self.capa['afirmaciones'] if a['tipo']=='INTERPRETACION'),7)
    def test_preserva_otros(self):
        c=self.combinar()
        for family,key in [('acontecimientos','id'),('afirmaciones','acontecimientoId')]:
            self.assertEqual([x for x in c[family] if x[key] not in self.capa['alcance']],[x for x in self.base[family] if x[key] not in self.capa['alcance']])
    def test_territorio(self):
        self.capa['acontecimientos'][0]['territorio']='CALI_UNIVALLE'
        with self.assertRaises(ValueError):self.combinar()
    def test_no_publicable(self):
        self.capa['publicable']=True
        with self.assertRaises(ValueError):self.combinar()
    def test_base_alterada(self):
        self.capa['sha256Base']='0'*64
        with self.assertRaises(ValueError):self.combinar()
    def test_no_aprobar_sin_evidencia(self):
        self.capa['evidencias']=[]
        with self.assertRaises(ValueError):self.combinar()
    def test_alcance(self):
        self.capa['acontecimientos'].pop()
        with self.assertRaises(ValueError):self.combinar()
