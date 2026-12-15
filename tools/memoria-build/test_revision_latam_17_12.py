import copy, hashlib, json, unittest
from urllib.parse import urlsplit
from revision_editorial import cargar_17_11,cargar_17_12,combinar,bytes_canonicos,EDITORIAL

class RevisionLatamII(unittest.TestCase):
    def setUp(self):
        self.base=cargar_17_11(); self.capa=json.loads((EDITORIAL/'revision_17_12.json').read_text()); self.c=cargar_17_12()
        self.audit=json.loads((EDITORIAL/'auditoria_lecturas_17_12.json').read_text()); self.inv=json.loads((EDITORIAL/'inventario_atlas.json').read_text())
    def test_alcance(self):
        self.assertEqual(set(self.capa['alcance']),{h['id'] for h in self.base['acontecimientos'] if h['revision']['estado']=='PENDIENTE'})
        self.assertEqual(len(self.capa['alcance']),15)
        self.assertEqual(sum(h['territorio']=='AMERICA_LATINA' and h['revision']['estado']=='APROBADO' for h in self.c['acontecimientos']),22)
    def test_total(self):
        self.assertEqual(len(self.c['acontecimientos']),50); self.assertEqual(len(self.c['fuentes']),74)
        self.assertFalse(any(h['revision']['estado']=='PENDIENTE' for h in self.c['acontecimientos']))
    def test_identidad(self):
        self.assertEqual(self.c['alias'],self.base['alias'])
        self.assertEqual([(h['id'],h['fecha']) for h in self.c['acontecimientos']],[(h['id'],h['fecha']) for h in self.base['acontecimientos']])
    def test_interpretaciones(self):
        self.assertEqual(sum(a['tipo']=='INTERPRETACION' and a['revision']['estado']=='RETENIDO' for a in self.c['afirmaciones']),50)
    def test_fuera_de_alcance(self):
        self.assertEqual([a for a in self.c['afirmaciones'] if a['acontecimientoId'] not in self.capa['alcance']],[a for a in self.base['afirmaciones'] if a['acontecimientoId'] not in self.capa['alcance']])
    def test_sin_respaldo(self):
        self.capa['evidencias']=[]
        with self.assertRaises(ValueError): combinar(self.base,self.capa,bytes_canonicos(self.base),microfase='17.12')
    def test_hash(self):
        self.assertEqual(self.audit['sha256Inventario'],hashlib.sha256((EDITORIAL/'inventario_atlas.json').read_bytes()).hexdigest())
    def test_fichas(self):
        self.assertEqual(len(self.audit['fichas']),14);self.assertFalse(self.audit['publicable'])
        self.assertEqual([(f['id'],f['enlacesOriginales']) for f in self.audit['fichas']],[(f['id'],f['enlaces']) for f in self.inv['fichas']])
        for f in self.audit['fichas']:
            self.assertEqual(f['estadoEditorial'],'PENDIENTE'); self.assertTrue(f['referenciaApaProvisional']); self.assertEqual(urlsplit(f['urlConsulta']).scheme,'https')
    def test_suplemento(self):
        l=json.loads((EDITORIAL/'lectura_financiacion_ley30.json').read_text());self.assertFalse(l['publicable']);self.assertEqual(l['estado'],'PENDIENTE')
        self.assertLessEqual(set(l['acontecimientos']),{h['id'] for h in self.c['acontecimientos']})
