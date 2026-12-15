import unittest
from auditar_calidad import audit_tokens, contrast, make_bom, TOKENS


class CalidadTest(unittest.TestCase):
    def setUp(self):
        self.source = TOKENS.read_text()
        self.data = {'variant': 'fossRelease', 'components': [
            {'group': 'org.example', 'name': 'demo', 'version': '1.2.3'},
            {'group': 'org.example', 'name': 'demo', 'version': '1.2.3'}]}

    def test_contraste_extremos(self):
        self.assertAlmostEqual(contrast('FF000000', 'FFFFFFFF'), 21)
        self.assertEqual(contrast('FF000000', 'FF000000'), 1)

    def test_no_opaco(self):
        with self.assertRaises(ValueError): contrast('00000000', 'FFFFFFFF')

    def test_paletas_reales(self):
        rows = audit_tokens(self.source)
        self.assertEqual(len(rows), 28)
        self.assertTrue(all(r['ok'] for r in rows))

    def test_detecta_contraste_insuficiente(self):
        rows = audit_tokens(self.source.replace('0xFF1F1F27,\n    textoSecundario', '0xFFF7F6F2,\n    textoSecundario', 1))
        self.assertTrue(any(not r['ok'] for r in rows))

    def test_tactil_insuficiente(self):
        with self.assertRaises(ValueError): audit_tokens(self.source.replace('TACTIL_MINIMA = 48', 'TACTIL_MINIMA = 47'))

    def test_falta_paleta(self):
        with self.assertRaises(ValueError): audit_tokens(self.source.replace('val MemoriaClara', 'val Otra'))

    def test_bom(self):
        bom = make_bom(self.data, 'fossRelease')
        self.assertEqual(bom['specVersion'], '1.6')
        self.assertEqual(len(bom['components']), 1)
        self.assertEqual(bom['components'][0]['purl'], 'pkg:maven/org.example/demo@1.2.3')

    def test_dependencias_pesadas_rechazadas(self):
        for grupo,nombre in [('androidx.compose.material','material-icons-extended-android'),('org.maplibre.gl','android-sdk')]:
            with self.subTest(nombre=nombre):
                datos={'variant':'fossRelease','components':[{'group':grupo,'name':nombre,'version':'1.0'}]}
                with self.assertRaises(ValueError): make_bom(datos,'fossRelease')

    def test_variante(self):
        with self.assertRaises(ValueError): make_bom(self.data, 'playRelease')

    def test_vacio(self):
        self.data['components'] = []
        with self.assertRaises(ValueError): make_bom(self.data, 'fossRelease')

    def test_version_invalida(self):
        self.data['components'][0]['version'] = '[1,2]'
        with self.assertRaises(ValueError): make_bom(self.data, 'fossRelease')

    def test_orden_determinista(self):
        self.data['components'].append({'group': 'a.b', 'name': 'otro', 'version': '2'})
        a = make_bom(self.data, 'fossRelease')
        self.data['components'].reverse()
        self.assertEqual(a, make_bom(self.data, 'fossRelease'))

    def test_variantes_independientes(self):
        play = dict(self.data, variant='playRelease')
        self.assertNotEqual(make_bom(self.data, 'fossRelease')['metadata'], make_bom(play, 'playRelease')['metadata'])
