import copy
import json
import unittest
from revision_editorial import cargar, cargar_17_08, combinar, bytes_canonicos, EDITORIAL


class RevisionLocalII(unittest.TestCase):
    def setUp(self):
        self.base = cargar()
        self.raw = bytes_canonicos(self.base)
        self.capa = json.loads((EDITORIAL / 'revision_17_08.json').read_text())

    def combinar(self):
        return combinar(self.base, self.capa, self.raw, microfase='17.08')

    def test_cobertura_local(self):
        c = cargar_17_08()
        local = [e for e in c['acontecimientos'] if e['territorio'] == 'CALI_UNIVALLE']
        self.assertEqual(len(local), 13)
        self.assertEqual(sum(e['revision']['estado'] == 'APROBADO' for e in local), 12)
        self.assertEqual(sum(e['revision']['estado'] == 'RETENIDO' for e in local), 1)
        self.assertEqual(len(c['fuentes']), 50)

    def test_identidad_fechas_alias(self):
        c = self.combinar()
        self.assertEqual([(e['id'],e['fecha']) for e in c['acontecimientos']], [(e['id'],e['fecha']) for e in self.base['acontecimientos']])
        self.assertEqual(c['alias'], self.base['alias'])

    def test_cierre_retenido(self):
        c = self.combinar()
        a = next(a for a in c['afirmaciones'] if a['id'] == 'hito_025_fact')
        self.assertEqual(a['revision']['estado'], 'RETENIDO')
        self.assertFalse(any(e['afirmacionId'] == a['id'] and e['revision']['estado'] == 'APROBADO' for e in c['evidencias']))

    def test_interpretaciones_retenidas(self):
        c = self.combinar()
        self.assertEqual(sum(a['revision']['estado']=='RETENIDO' and a['tipo']=='INTERPRETACION' for a in c['afirmaciones']),13)

    def test_preserva_revisiones_previas_y_otros_territorios(self):
        c = self.combinar()
        for family, idkey in [('acontecimientos','id'),('afirmaciones','acontecimientoId')]:
            self.assertEqual([x for x in c[family] if x[idkey] not in self.capa['alcance']], [x for x in self.base[family] if x[idkey] not in self.capa['alcance']])
        approved = [f for f in self.base['fuentes'] if f['revision']['estado']=='APROBADO']
        self.assertTrue(all(f in c['fuentes'] for f in approved))

    def test_no_aprobar_sin_respaldo(self):
        a = next(a for a in self.capa['afirmaciones'] if a['id']=='hito_025_fact')
        a['revision']['estado']='APROBADO'
        with self.assertRaises(ValueError): self.combinar()

    def test_base_alterada(self):
        self.capa['sha256Base']='0'*64
        with self.assertRaises(ValueError): self.combinar()

    def test_alcance_incompleto(self):
        self.capa['acontecimientos'].pop()
        with self.assertRaises(ValueError): self.combinar()

    def test_no_sobrescribe_fuentes_aprobadas(self):
        f = copy.deepcopy(next(f for f in self.base['fuentes'] if f['revision']['estado']=='APROBADO'))
        f['revision']['numero']=3
        self.capa['fuentes'].append(f)
        with self.assertRaises(ValueError): self.combinar()

    def test_no_publicable(self):
        self.capa['publicable']=True
        with self.assertRaises(ValueError): self.combinar()
