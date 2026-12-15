import json, unittest, copy
from revision_editorial import cargar_17_10,cargar_17_11,combinar,bytes_canonicos,EDITORIAL
class RevisionLatamI(unittest.TestCase):
    def setUp(self):
        self.base=cargar_17_10(); self.capa=json.loads((EDITORIAL/'revision_17_11.json').read_text()); self.c=cargar_17_11()
    def test_hitos(self):
        self.assertEqual(len(self.capa['alcance']),7); self.assertEqual(len(self.c['fuentes']),64)
        self.assertTrue(all(h['revision']['estado']=='APROBADO' for h in self.capa['acontecimientos']))
    def test_identidad(self):
        self.assertEqual(self.c['alias'],self.base['alias']); self.assertEqual([(h['id'],h['fecha']) for h in self.c['acontecimientos']],[(h['id'],h['fecha']) for h in self.base['acontecimientos']])
    def test_interpretaciones(self):
        self.assertEqual(sum(a['tipo']=='INTERPRETACION' and a['revision']['estado']=='RETENIDO' for a in self.capa['afirmaciones']),7)
    def test_fuera_de_alcance(self):
        self.assertEqual([a for a in self.c['afirmaciones'] if a['acontecimientoId'] not in self.capa['alcance']],[a for a in self.base['afirmaciones'] if a['acontecimientoId'] not in self.capa['alcance']])
    def test_sin_respaldo(self):
        self.capa['evidencias']=[]
        with self.assertRaises(ValueError): combinar(self.base,self.capa,bytes_canonicos(self.base),microfase='17.11')
    def test_lectura(self):
        l=json.loads((EDITORIAL/'lectura_financiacion_ley30.json').read_text()); self.assertFalse(l['publicable']); self.assertEqual(l['estado'],'PENDIENTE')
        self.assertLessEqual(set(l['acontecimientos']),{h['id'] for h in self.c['acontecimientos']})
        fuentes={f['id'] for f in l['fuentes']}; self.assertEqual(len(fuentes),len(l['fuentes']))
        for s in l['secciones']: self.assertTrue(s['fuentes']); self.assertLessEqual(set(s['fuentes']),fuentes)
    def test_matricula(self):
        l=json.loads((EDITORIAL/'lectura_financiacion_ley30.json').read_text()); a,b=[x['estudiantes'] for x in l['datosMatricula']['valores']]; self.assertEqual(round((b/a-1)*100),262)
