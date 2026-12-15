import copy
import json
import unittest
from catalogo_revision_temporal import ACTA, ASSET, preparar
from catalogo_publico import ASSET as PUBLICO, canonico
from marco_manuscrito import cargar_17_13

class RevisionTemporalTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.base = cargar_17_13()
        cls.acta = json.loads(ACTA.read_text())
        cls.lote = json.loads((ACTA.parent/'lote_revision_publicacion.json').read_text())

    def test_temporal_separado_y_versionado(self):
        salida = preparar(self.base,self.lote,self.acta)
        self.assertEqual(len(salida['acontecimientos']),48)
        self.assertEqual(ASSET.read_bytes(), canonico(salida)+b'\n')
        self.assertIn('/src/debug/assets/', str(ASSET))
        self.assertEqual(json.loads(PUBLICO.read_text())['acontecimientos'],[])
        self.assertEqual(len(salida['afirmaciones']),48)
    
    def test_rechaza_hash_alterado_y_uso_publico(self):
        acta = copy.deepcopy(self.acta)
        acta['autorizaciones'][0]['sha256'] = '0'*64
        with self.assertRaises(ValueError):
            preparar(self.base,self.lote,acta)
        acta = copy.deepcopy(self.acta)
        acta['uso'] = 'PUBLICO'
        with self.assertRaises(ValueError):
            preparar(self.base,self.lote,acta)

    def test_retirar_candidato_no_modifica_publico(self):
        acta = copy.deepcopy(self.acta)
        id = acta['autorizaciones'].pop()['acontecimientoId']
        salida = preparar(self.base,self.lote,acta)
        self.assertEqual(len(salida['acontecimientos']),47)
        self.assertNotIn(id,{e['id'] for e in salida['acontecimientos']})
        self.assertEqual(json.loads(PUBLICO.read_text())['acontecimientos'],[])
