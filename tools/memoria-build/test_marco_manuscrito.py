import json
import unittest
from marco_manuscrito import cargar_17_13, combinar_marco
from revision_editorial import EDITORIAL, cargar_17_12


class MarcoTest(unittest.TestCase):
    def setUp(self):
        self.base = cargar_17_12()
        self.m = json.loads((EDITORIAL/'marco_manuscrito_17_13.json').read_text())

    def rechazar(self):
        with self.assertRaises(ValueError):
            combinar_marco(self.base, self.m)

    def test_integracion(self):
        c = cargar_17_13()
        self.assertEqual(c['revisionContenido'], 8)
        self.assertEqual((len(c['conceptos']), len(c['vinculosConceptos']), len(c['fuentes'])), (6,18,75))
        for k in ('acontecimientos','afirmaciones','evidencias','alias'):
            self.assertEqual(c[k], self.base[k])
        self.assertEqual(c['fuentes'][:-1], self.base['fuentes'])

    def test_hash(self):
        self.m['sha256Base'] = '0'*64
        self.rechazar()

    def test_no_publicacion(self):
        self.m['publicable'] = True
        self.rechazar()

    def test_testimonios(self):
        self.m['politicaTestimonios']['testimonios'] = [{'texto':'prueba'}]
        self.rechazar()

    def test_narrativa_transversal(self):
        self.m['dimensiones'][-1]['rol'] = 'DIMENSION_INICIAL'
        self.rechazar()

    def test_estado(self):
        self.m['conceptos'][0]['revision']['estado'] = 'APROBADO'
        self.rechazar()

    def test_vinculo_ajeno(self):
        self.m['vinculosConceptos'][0]['afirmacionId'] = 'hito_001_fact'
        self.rechazar()

    def test_ruta_rota(self):
        self.m['rutas'][0]['pasos'].pop()
        self.rechazar()

    def test_resultado_no_hecho(self):
        self.m['resultadosEstudio'][0]['tipo'] = 'HECHO'
        self.rechazar()

    def test_limites(self):
        self.assertEqual(self.m['metodologia']['periodosMetodologia'], [2018,2019,2021])
        self.assertEqual(self.m['metodologia']['periodosEtica'], [2018,2020,2021])
        self.m['metodologia']['muestra'] = 400
        self.rechazar()

    def test_ley30(self):
        self.assertEqual(sum('lectura_financiacion_ley30.json' in r['lecturasComplementarias'] for r in self.m['rutas']),2)
        self.assertFalse(json.loads((EDITORIAL/'lectura_financiacion_ley30.json').read_text())['publicable'])
        self.m['rutas'][0]['lecturasComplementarias'] = ['../privado.odt']
        self.rechazar()

    def test_ejes_problematicas(self):
        a = self.m['ampliacionProblematicas']
        self.assertEqual(a['conceptoId'], 'concepto_marco_z')
        self.assertEqual(sum(x['tipo'] == 'HIPOTESIS_AMPLIACION' for x in a['ejes']), 3)
        self.assertFalse(a['publicable'])
        self.assertTrue(all(x['estado'] == 'RETENIDO' for x in a['ejes']))
        self.assertEqual(len(cargar_17_13()['afirmaciones']), len(self.base['afirmaciones']))

    def test_ejes_no_publicables(self):
        self.m['ampliacionProblematicas']['publicable'] = True
        self.rechazar()

    def test_ejes_hipotesis_no_hallazgo(self):
        self.m['ampliacionProblematicas']['ejes'][1]['tipo'] = 'SINTESIS_MANUSCRITO'
        self.rechazar()

    def test_ejes_sin_localizador(self):
        self.m['ampliacionProblematicas']['ejes'][2]['localizador'] = ''
        self.rechazar()

    def test_ejes_sin_contraste(self):
        self.m['ampliacionProblematicas']['ejes'][3]['contraste'] = ''
        self.rechazar()

    def test_reconocimiento_hipotesis(self):
        e = next(x for x in self.m['ampliacionProblematicas']['ejes'] if x['id'] == 'z_caudillismo')['reconocimiento']
        self.assertEqual(e['tipo'], 'HIPOTESIS_AMPLIACION')
        self.assertFalse(e['publicable'])
        self.assertIn('asambleas', e['patronObservable'])
        self.assertIn('cámaras', e['patronObservable'])
        self.assertEqual(len(e['criteriosContraste']), 4)
        self.assertEqual(len(e['preguntas']), 3)
        self.assertEqual(combinar_marco(self.base, self.m)['afirmaciones'], self.base['afirmaciones'])

    def test_reconocimiento_no_publicable(self):
        self.m['ampliacionProblematicas']['ejes'][1]['reconocimiento']['publicable'] = True
        self.rechazar()

    def test_reconocimiento_no_resultado(self):
        self.m['ampliacionProblematicas']['ejes'][1]['reconocimiento']['tipo'] = 'RESULTADO_ESTUDIO'
        self.rechazar()

    def test_reconocimiento_sin_contraste(self):
        self.m['ampliacionProblematicas']['ejes'][1]['reconocimiento']['criteriosContraste'] = []
        self.rechazar()
