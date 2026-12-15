import json
import hashlib
from pathlib import Path
import tempfile
import unittest
import zipfile
from unittest.mock import patch
from auditar_apk import auditar, medir, REQUERIDOS
from auditar_debug import auditar_debug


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

    def escribir(self, omitir='', extra=(), abi='arm64-v8a', revisados=False):
        with zipfile.ZipFile(self.apk, 'w') as z:
            hash_osm = "a"*64
            mapa = json.dumps({"version":1,"osm_normalizado_sha256":hash_osm,"elementos":[{"capa":"campus_edificios"},{"capa":"campus_vias"}]}).encode()
            grafo = json.dumps({"campus_graph":{"nodos":1,"osm_sha256":hash_osm},"features":[{}]}).encode()
            contenido = {
                'assets/campus/campus.db': b'SQLite format 3\0fixture',
                'assets/campus/campus.db.sha256': hashlib.sha256(b'SQLite format 3\0fixture').hexdigest().encode(),
                'assets/mapa-campus/campus.vector.json': mapa,
                'assets/mapa-campus/campus.vector.sha256': (hashlib.sha256(mapa).hexdigest()+"\n").encode(),
                'assets/mapa-campus/senderos.geojson': grafo,
                'assets/mapa-campus/rutas.manifiesto.json': json.dumps(dict(version=1,modo='seleccion_manual',grafo_sha256=hashlib.sha256(grafo).hexdigest(),accesos_revisados=revisados)).encode(),
                'assets/memoria/catalogo_publico.json': json.dumps({k:[{}] for k in ('acontecimientos','afirmaciones','fuentes','evidencias')}).encode()
            }
            for n in sorted(REQUERIDOS - {omitir}):
                z.writestr(n, contenido.get(n,b'fixture'))
            tabla=b'[{}]'
            if omitir!='assets/horarios/II-2026/bloques.json':
                z.writestr('assets/horarios/II-2026/bloques.json',tabla)
            if omitir!='assets/horarios/II-2026/manifiesto.json':
                z.writestr('assets/horarios/II-2026/manifiesto.json',json.dumps(dict(periodo='II-2026',tabla='bloques.json',esquema=1,filas=1,sha256=hashlib.sha256(tabla).hexdigest())))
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

    def test_acceso_no_revisado_rechazado(self):
        self.escribir(extra=['assets/mapa-campus/accesos.tsv'])
        self.assertFalse(medir(self.apk)['errores'] == [])

    def test_acceso_revisado_ausente_rechazado(self):
        self.escribir(revisados=True)
        self.assertTrue(medir(self.apk)['errores'])

    def test_manifiesto_ausente(self):
        self.escribir(omitir='assets/mapa-campus/rutas.manifiesto.json')
        self.assertTrue(medir(self.apk)['errores'])

    def test_debug_abi_correcta(self):
        self.metadata(variante='fossDebug')
        r=auditar_debug(self.meta,'arm64-v8a')
        self.assertTrue(r['aprobado_debug_empaquetado'])
        self.assertFalse(r['acreditacion_release'])
        self.assertFalse(auditar_debug(self.meta,'x86_64')['aprobado_debug_empaquetado'])

    def test_debug_rechaza_metadata_release(self):
        with self.assertRaises(ValueError): auditar_debug(self.meta,'arm64-v8a')

    def test_horario_faltante_rechazado(self):
        self.escribir(omitir='assets/horarios/II-2026/bloques.json')
        self.assertTrue(medir(self.apk)['errores'])
        self.escribir(omitir='assets/horarios/II-2026/manifiesto.json')
        self.assertTrue(medir(self.apk)['errores'])

    def test_db_corrupta_rechazada(self):
        self.escribir(omitir='assets/campus/campus.db')
        with zipfile.ZipFile(self.apk,'a') as z:
            z.writestr('assets/campus/campus.db','no sqlite')
        self.assertTrue(medir(self.apk)['errores'])

    def test_debug_separa_estado_editorial_de_release(self):
        self.escribir(omitir='assets/memoria/catalogo_publico.json')
        with zipfile.ZipFile(self.apk,'a') as z:
            z.writestr('assets/memoria/catalogo_publico.json',json.dumps({k:[] for k in ('acontecimientos','afirmaciones','evidencias','fuentes')}))
        self.assertFalse(medir(self.apk,modo_debug=True)['errores'])
        self.assertTrue(medir(self.apk)['errores'])

    def test_limite_incluyente(self):
        with patch('auditar_apk.LIMITE', self.apk.stat().st_size):
            self.assertFalse(medir(self.apk)['errores'])
        with patch('auditar_apk.LIMITE', self.apk.stat().st_size - 1):
            self.assertTrue(medir(self.apk)['errores'])

    def test_recurso_offline_ausente(self):
        self.escribir(omitir='assets/mapa-campus/campus.vector.json')
        self.assertFalse(auditar(self.meta, self.mapping)['aprobado_empaquetado'])

    def test_catalogo_publico_vacio(self):
        self.escribir(omitir='assets/memoria/catalogo_publico.json')
        with zipfile.ZipFile(self.apk,'a') as z:
            z.writestr('assets/memoria/catalogo_publico.json', '{"acontecimientos":[]}')
        self.assertFalse(auditar(self.meta,self.mapping)['aprobado_empaquetado'])

    def test_maplibre_residual_rechazado(self):
        self.escribir(extra=['lib/arm64-v8a/libmaplibre.so'])
        self.assertFalse(auditar(self.meta,self.mapping)['aprobado_empaquetado'])

    def test_hash_vector_distinto(self):
        self.escribir(omitir='assets/mapa-campus/campus.vector.sha256')
        with zipfile.ZipFile(self.apk,'a') as z:
            z.writestr('assets/mapa-campus/campus.vector.sha256','0'*64)
        self.assertFalse(auditar(self.meta,self.mapping)['aprobado_empaquetado'])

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
