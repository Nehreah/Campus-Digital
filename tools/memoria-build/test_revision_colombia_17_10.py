import copy,json,unittest
from revision_editorial import cargar_17_09,cargar_17_10,combinar,bytes_canonicos,EDITORIAL

class RevisionColombiaII(unittest.TestCase):
    def setUp(self):
        self.base=cargar_17_09()
        self.raw=bytes_canonicos(self.base)
        self.capa=json.loads((EDITORIAL/'revision_17_10.json').read_text())
    def combinar(self):
        return combinar(self.base,self.capa,self.raw,microfase='17.10')
    def test_cobertura(self):
        c=cargar_17_10(); co=[h for h in c['acontecimientos'] if h['territorio']=='COLOMBIA']
        self.assertEqual(len(co),15)
        self.assertEqual(sum(h['revision']['estado']=='APROBADO' for h in co),14)
        self.assertEqual(sum(h['revision']['estado']=='RETENIDO' for h in co),1)
        self.assertEqual(len(c['fuentes']),59)
    def test_identidad(self):
        c=self.combinar(); self.assertEqual(c['alias'],self.base['alias'])
        self.assertEqual([(h['id'],h['fecha']) for h in c['acontecimientos']],[(h['id'],h['fecha']) for h in self.base['acontecimientos']])
    def test_interpretaciones(self):
        self.assertEqual(sum(a['revision']['estado']=='RETENIDO' for a in self.capa['afirmaciones'] if a['tipo']=='INTERPRETACION'),8)
    def test_preserva_otros(self):
        c=self.combinar()
        for family,key in [('acontecimientos','id'),('afirmaciones','acontecimientoId')]:
            self.assertEqual([x for x in c[family] if x[key] not in self.capa['alcance']],[x for x in self.base[family] if x[key] not in self.capa['alcance']])
    def test_fuente_anterior(self):
        self.capa['fuentes'].append(dict(next(x for x in self.base['fuentes'] if x['id']=='fuente_c7'),revision={'numero':5,'estado':'APROBADO','nota':'Cambio no autorizado'}))
        with self.assertRaises(ValueError):self.combinar()
    def test_no_publicable(self):
        self.capa['publicable']=True
        with self.assertRaises(ValueError):self.combinar()
    def test_base_alterada(self):
        self.capa['sha256Base']='0'*64
        with self.assertRaises(ValueError):self.combinar()
    def test_no_aprobar_sin_evidencia(self):
        self.capa['evidencias']=[e for e in self.capa['evidencias'] if e['afirmacionId']!='hito_050_fact']
        with self.assertRaises(ValueError):self.combinar()
    def test_alcance(self):
        self.capa['acontecimientos'].pop()
        with self.assertRaises(ValueError):self.combinar()
    def test_distincion_montos(self):
        e=next(x for x in self.capa['evidencias'] if x['afirmacionId']=='hito_041_fact' and x['fuenteId']=='fuente_co_cut2018')
        self.assertEqual(e['papel'],'CONTEXTUALIZA')
        self.assertIn('no prueba de ejecución',e['nota'])
