import copy
import json
import unittest
from catalogo_publico import AUTORIZACIONES, ASSET, ROOT, candidato, canonico, digest, generar
from marco_manuscrito import cargar_17_13

class CatalogoPublicoTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.base = cargar_17_13()
        cls.elegible = next(e['id'] for e in cls.base['acontecimientos'] if e['revision']['estado'] == 'APROBADO')
        cls.retenido = next(e['id'] for e in cls.base['acontecimientos'] if e['revision']['estado'] != 'APROBADO')
    def acta(self, eid=None):
        a = {'versionEsquema': 1, 'revisionContenido': 2, 'autorizaciones': []}
        if eid:
            a['autorizaciones'].append({'acontecimientoId': eid, 'sha256': digest(candidato(self.base, eid)), 'actaRevision': 'ACTA FICTICIA DE PRUEBA'})
        return a
    def test_acta_real_vacia(self):
        c = generar(self.base, json.loads(AUTORIZACIONES.read_text()))
        self.assertEqual(canonico(c)+b'\n', ASSET.read_bytes())
        self.assertEqual(len(c['acontecimientos']),len(json.loads(AUTORIZACIONES.read_text())['autorizaciones']))
    def test_autorizacion_no_es_aprobacion_provisional(self):
        self.assertFalse(generar(self.base, self.acta())['acontecimientos'])
    def test_autorizacion_exacta(self):
        c = generar(self.base, self.acta(self.elegible))
        self.assertEqual([self.elegible], [e['id'] for e in c['acontecimientos']])
        self.assertTrue(c['afirmaciones'] and c['evidencias'] and c['fuentes'])
        self.assertTrue(all(a['tipo']=='HECHO' for a in c['afirmaciones']))
        self.assertTrue(all(not c[k] for k in ('conceptos','medios','lugares','vinculosConceptos','relaciones')))
        self.assertTrue(all(not r['revision']['nota'] for k in ('acontecimientos','afirmaciones','fuentes','evidencias') for r in c[k]))
    def test_concepto_y_vinculo_entran_solo_si_aprobados(self):
        base=copy.deepcopy(self.base)
        eid=self.elegible
        c=candidato(base,eid)
        afirmacion=c['afirmaciones'][0]['id']
        fuente=c['fuentes'][0]['id']
        base['conceptos']=[{'id':'concepto_prueba','titulo':'Concepto sintético','definicion':'Definición de prueba',
                           'fuenteId':fuente,'revision':{'estado':'APROBADO','nota':''}}]
        base['vinculosConceptos']=[{'acontecimientoId':eid,'conceptoId':'concepto_prueba','afirmacionId':afirmacion,
                                  'explicacion':'Explicación de prueba','revision':{'estado':'APROBADO','nota':''}}]
        nuevo=candidato(base,eid)
        self.assertTrue(nuevo['conceptos'] and nuevo['vinculosConceptos'])
        with self.assertRaises(ValueError): generar(base,self.acta(eid))
        a=self.acta(eid);a['autorizaciones'][0]['sha256']=digest(nuevo)
        publico=generar(base,a)
        self.assertEqual(len(publico['conceptos']),1)
        self.assertEqual(len(publico['vinculosConceptos']),1)
        base['vinculosConceptos'][0]['revision']['estado']='PENDIENTE'
        self.assertFalse(candidato(base,eid)['conceptos'])

    def test_retenido_rechazado(self):
        with self.assertRaises(ValueError): candidato(self.base, self.retenido)
    def test_cambio_invalida_digest(self):
        base=copy.deepcopy(self.base)
        next(e for e in base['acontecimientos'] if e['id']==self.elegible)['titulo']+=' cambiado'
        with self.assertRaises(ValueError): generar(base,self.acta(self.elegible))
    def test_acta_vacia_rechazada(self):
        a=self.acta(self.elegible); a['autorizaciones'][0]['actaRevision']=' '
        with self.assertRaises(ValueError): generar(self.base,a)
    def test_autorizacion_duplicada(self):
        a=self.acta(self.elegible); a['autorizaciones']*=2
        with self.assertRaises(ValueError): generar(self.base,a)
    def test_sin_respaldo_rechazado(self):
        base=copy.deepcopy(self.base); base['evidencias']=[]
        with self.assertRaises(ValueError): candidato(base,self.elegible)
    def test_conservacion_editorial(self):
        p=ROOT/'content/memoria/editorial'
        self.assertTrue((p/'lectura_financiacion_ley30.json').is_file())
        m=json.loads((p/'marco_manuscrito_17_13.json').read_text())
        self.assertTrue(next(e for e in m['ampliacionProblematicas']['ejes'] if e['id']=='z_caudillismo')['reconocimiento'])
    def test_solo_asset_publico(self):
        self.assertEqual(['catalogo_publico.json'], sorted(p.name for p in ASSET.parent.iterdir()))

if __name__ == '__main__': unittest.main()
