import unittest
from pathlib import Path
import tempfile
import json
import auditar_base as a

class AuditoriaBaseTest(unittest.TestCase):
    def test_atlas_real(self):
        datos = a.eventos((Path(__file__).resolve().parents[2]/a.ATLAS).read_text(encoding='utf-8'))
        self.assertEqual(len(datos), 50)
        self.assertEqual(len({r for e in datos for r in e['refs']}), 41)

    def test_no_ejecuta_html(self):
        datos = a.eventos('const allEvents=[{"year":1918,"geo":"x","title":"a","refs":[]}];throw Error();')
        self.assertEqual(datos[0]['year'], 1918)

    def test_rechaza_entrada_ambigua(self):
        with self.assertRaises(ValueError): a.eventos('const allEvents=[];const allEvents=[];')

    def test_rechaza_registros_invalidos(self):
        for texto in ['const allEvents=[];', 'const allEvents=[{}];', 'const allEvents={};', 'const allEvents=[{"year":true,"geo":"a","title":"b","refs":[]}];']:
            with self.subTest(texto=texto), self.assertRaises(ValueError): a.eventos(texto)

    def test_detecta_archivos_ausentes(self):
        with tempfile.TemporaryDirectory() as t:
            resultado = a.auditar(Path(t))
            self.assertTrue(resultado['errores_estaticos'])
            self.assertFalse(any(resultado['recursos_locales'].values()))
            self.assertEqual(resultado['apk_historicos'], [])

    def test_hash(self):
        with tempfile.TemporaryDirectory() as t:
            p=Path(t)/'a'; p.write_bytes(b'abc')
            self.assertEqual(a.hash_archivo(p),'ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad')

if __name__ == '__main__': unittest.main()
