import json
from pathlib import Path
import tempfile
import unittest
import zipfile
from unittest.mock import patch
from auditar_apk import auditar, medir, REQUERIDOS


class AuditoriaTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.apk = self.root / 'app.apk'
        self.meta = self.root / 'output-metadata.json'
        self.mapping = self.root / 'mapping.txt'
        self.mapping.write_text('fixture -> a:\n')
        self.escribir()
        self.metadata()

    def escribir(self, omitir='', extra=(), abi='arm64-v8a'):
        with zipfile.ZipFile(self.apk, 'w') as z:
            for n in sorted(REQUERIDOS - {omitir}):
                z.writestr(n, b'fixture')
            if abi:
                z.writestr(f'lib/{abi}/libfixture.so', b'fixture')
            for n in extra:
                z.writestr(n, b'fixture')

    def metadata(self, variante='fossRelease', filtros=None, nombre='app.apk'):
        self.meta.write_text(json.dumps({'variantName': variante, 'elements': [
            {'outputFile': nombre, 'filters': [] if filtros is None else filtros}]}))

    def test_valido_sintetico_no_certifica_release(self):
        r = auditar(self.meta, self.mapping)
        self.assertTrue(r['aprobado_empaquetado'])
        self.assertFalse(r['acreditacion_release'])
        self.assertEqual(r['apk'][0]['nativos_comprimidos_por_abi'], {'arm64-v8a': 7})

    def test_limite_incluyente(self):
        with patch('auditar_apk.LIMITE', self.apk.stat().st_size):
            self.assertFalse(medir(self.apk)['errores'])
        with patch('auditar_apk.LIMITE', self.apk.stat().st_size - 1):
            self.assertTrue(medir(self.apk)['errores'])

    def test_recurso_offline_ausente(self):
        self.escribir(omitir='assets/mapa-campus/campus.pmtiles')
        self.assertFalse(auditar(self.meta, self.mapping)['aprobado_empaquetado'])

    def test_horario_adicional(self):
        self.assertFalse(auditar(self.meta, self.mapping, ['assets/horario.json'])['aprobado_empaquetado'])

    def test_borrador(self):
        self.escribir(extra=['assets/memoria/editorial/catalogo.json'])
        self.assertFalse(auditar(self.meta, self.mapping)['aprobado_empaquetado'])

    def test_nativos_ausentes(self):
        self.escribir(abi='')
        self.assertFalse(auditar(self.meta, self.mapping)['aprobado_empaquetado'])

    def test_debug_rechazado(self):
        self.metadata(variante='fossDebug')
        with self.assertRaises(ValueError):
            auditar(self.meta, self.mapping)

    def test_solo_split_rechazado(self):
        self.metadata(filtros=[{'filterType': 'ABI', 'value': 'arm64-v8a'}])
        with self.assertRaises(ValueError):
            auditar(self.meta, self.mapping)

    def test_mapping_ausente(self):
        self.mapping.unlink()
        with self.assertRaises(ValueError):
            auditar(self.meta, self.mapping)

    def test_ruta_invalida(self):
        self.metadata(nombre='../app.apk')
        with self.assertRaises(ValueError):
            auditar(self.meta, self.mapping)

    def test_zip_corrupto(self):
        self.apk.write_bytes(b'no es apk')
        with self.assertRaises(zipfile.BadZipFile):
            auditar(self.meta, self.mapping)

    def test_split_abi_inconsistente(self):
        split = self.root / 'split.apk'
        split.write_bytes(self.apk.read_bytes())
        d = json.loads(self.meta.read_text())
        d['elements'].append({'outputFile': 'split.apk', 'filters': [{'filterType': 'ABI', 'value': 'x86_64'}]})
        self.meta.write_text(json.dumps(d))
        self.assertFalse(auditar(self.meta, self.mapping)['aprobado_empaquetado'])


if __name__ == '__main__':
    unittest.main()
