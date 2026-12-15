import unittest
from paquete_revision import preparar
from catalogo_publico import cargar_17_13, digest

class PaqueteRevisionTest(unittest.TestCase):
    def test_lote_no_autoriza(self):
        lote=preparar(cargar_17_13())
        self.assertEqual(len(lote['candidatos']),48)
        self.assertEqual(len(lote['excluidos']),2)
        for c in lote['candidatos']:
            self.assertEqual(c['decision'],'PENDIENTE')
            self.assertFalse(c['actaRevision'])
            self.assertEqual(c['sha256'],digest(c['contenido']))
