import json
from pathlib import Path
import tempfile
import unittest
import zipfile
import verificar as v


class IntegracionTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)

    def apk(self, name, dex=b'dex', comment=b'', extra=None):
        p = self.root / name
        with zipfile.ZipFile(p, 'w') as z:
            z.writestr(zipfile.ZipInfo('AndroidManifest.xml'), b'manifest')
            z.writestr(zipfile.ZipInfo('classes.dex'), dex)
            if extra:
                z.writestr(extra, b'extra')
            z.comment = comment
        return p

    def test_preflight_ausente(self):
        self.assertEqual(v.preflight(self.root)['archivos_base_ausentes'], list(v.BASE))

    def test_preflight_presencia_no_acredita(self):
        for name in v.BASE:
            p = self.root / name; p.parent.mkdir(parents=True, exist_ok=True); p.touch()
        self.assertEqual(v.preflight(self.root)['archivos_base_ausentes'], [])
        self.assertFalse(v.preflight(self.root)['publicacion_acreditada'])

    def test_iguales(self):
        self.assertTrue(v.comparar(self.apk('a'), self.apk('b'))['bytes_identicos'])

    def test_mismo_archivo(self):
        a = self.apk('a')
        with self.assertRaises(ValueError): v.comparar(a, a)

    def test_codigo_distinto(self):
        r = v.comparar(self.apk('a'), self.apk('b', dex=b'otro'))
        self.assertEqual(r['entradas_distintas'], ['classes.dex']); self.assertFalse(r['bytes_identicos'])

    def test_metadata_distinta(self):
        r = v.comparar(self.apk('a'), self.apk('b', comment=b'otro'))
        self.assertEqual(r['entradas_distintas'], []); self.assertFalse(r['bytes_identicos'])

    def test_entrada_adicional(self):
        r = v.comparar(self.apk('a'), self.apk('b', extra='assets/a'))
        self.assertEqual(r['solo_b'], ['assets/a'])

    def test_apk_invalido(self):
        p = self.root / 'bad'; p.write_text('bad')
        with self.assertRaises(zipfile.BadZipFile): v.inventario_apk(p)

    def test_ruta_insegura(self):
        with self.assertRaises(ValueError): v.inventario_apk(self.apk('a', extra='../x'))

    def test_inventario(self):
        p = self.root / 'a'; p.write_bytes(b'a')
        m = self.root / 'm.json'; m.write_text(json.dumps({'archivos': {'a': v.sha256(p)}}))
        self.assertEqual(v.verificar_entrega(self.root, m)['verificados'], 1)
        p.write_bytes(b'b'); self.assertEqual(v.verificar_entrega(self.root, m)['diferencias'], ['a'])
        p.unlink(); self.assertEqual(v.verificar_entrega(self.root, m)['diferencias'], ['a'])

    def test_inventario_escape(self):
        m = self.root / 'm.json'; m.write_text(json.dumps({'archivos': {'../a': '0'}}))
        with self.assertRaises(ValueError): v.verificar_entrega(self.root, m)

    def test_inventario_vacio(self):
        m = self.root / 'm.json'; m.write_text('{"archivos": {}}')
        with self.assertRaises(ValueError): v.verificar_entrega(self.root, m)


if __name__ == '__main__': unittest.main()
