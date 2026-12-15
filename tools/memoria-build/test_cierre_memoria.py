"""17.32: comprobaciones de integración del parche, no certificación de release."""
import json
import re
import sqlite3
import unittest
from contextlib import closing
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
MAIN = ROOT / 'feature/historia/src/main'
SQL = ROOT / 'core/database/src/main/sqldelight'
TABLES = ('memoria_exploracion', 'memoria_marcador', 'memoria_intento', 'memoria_sello')
DB8 = SQL / 'databases/8.db'
MIG = SQL / 'com/campusdigital/core/database/7.sqm'

class CierreMemoriaTest(unittest.TestCase):
    def test_ddl_sobre_fixture_sintetico(self):
        # Esto NO representa la base 7 original, que debe probarse por separado.
        with closing(sqlite3.connect(':memory:')) as db:
            db.executescript('CREATE TABLE fixture_anterior(id INTEGER PRIMARY KEY, valor TEXT); INSERT INTO fixture_anterior VALUES(1,\'conservar\');')
            db.executescript(MIG.read_text())
            self.assertEqual(db.execute('SELECT valor FROM fixture_anterior').fetchone(), ('conservar',))
            self.assertEqual(db.execute('PRAGMA integrity_check').fetchone(), ('ok',))
            with closing(sqlite3.connect(DB8.as_uri()+'?mode=ro', uri=True)) as ref:
                for t in TABLES:
                    sql = 'SELECT sql FROM sqlite_master WHERE type=\'table\' AND name=?'
                    self.assertEqual(db.execute(sql, (t,)).fetchone(), ref.execute(sql, (t,)).fetchone())
                    self.assertEqual(db.execute(f'SELECT count(*) FROM {t}').fetchone(), (0,))

    def test_esquema_respaldo_coincide_con_db8(self):
        source = (ROOT/'core/database/src/main/kotlin/com/campusdigital/core/database/respaldo/EsquemaRespaldo.kt').read_text()
        extension = source.split('internal val tablasProgresoMemoria = listOf(', 1)[1]
        with closing(sqlite3.connect(DB8.as_uri()+'?mode=ro', uri=True)) as db:
            self.assertEqual(db.execute('PRAGMA user_version').fetchone(), (8,))
            self.assertEqual(db.execute('PRAGMA integrity_check').fetchone(), ('ok',))
            for t in TABLES:
                line = next(x for x in extension.splitlines() if f'Tabla("{t}"' in x)
                cols = re.findall(r'Columna\("([^"]+)", \'([TIB])\', (true|false)\)', line)
                self.assertEqual([(r[1], r[2][0], 'false' if r[3] else 'true') for r in db.execute(f'PRAGMA table_info({t})')], cols)

    def test_respaldo_extension_en_transaccion(self):
        s = (ROOT/'core/database/src/main/kotlin/com/campusdigital/core/database/respaldo/RespaldoSql.kt').read_text()
        self.assertIn('base.transaction {', s)
        self.assertIn('tablasProgresoMemoria.asReversed()', s)
        self.assertIn('tablasRespaldoOriginales.size + i', s)

    def test_catalogo_publico_sin_borradores(self):
        asset = MAIN/'assets/memoria/catalogo_publico.json'
        self.assertEqual([asset], sorted(p for p in (MAIN/'assets').rglob('*') if p.is_file()))
        data = json.loads(asset.read_text())
        acta = json.loads((ROOT/"content/memoria/editorial/autorizaciones_publicas.json").read_text())
        self.assertEqual({e["id"] for e in data["acontecimientos"]}, {a["acontecimientoId"] for a in acta["autorizaciones"]})

    def test_recursos_runtime_con_licencia(self):
        fox = ROOT/'content/memoria/fox'
        editorial = json.loads((fox/'master/manifest.json').read_text())['assets']
        pixel = json.loads((fox/'pixel/manifest.json').read_text())
        self.assertTrue(all(e['license'] == 'GPL-3.0-or-later' for e in editorial))
        self.assertEqual(pixel['license'], 'GPL-3.0-or-later')
        esperados = {ROOT/p for e in editorial for p in e['files'] if p.endswith('.xml')}
        esperados |= {ROOT/c['sheet']['path'] for c in pixel['clips'].values()}
        self.assertEqual(esperados, set(p for p in (MAIN/'res').rglob('*') if p.is_file()))

    def test_sin_permisos_propios_de_memoria(self):
        for manifest in (ROOT/'feature/historia').rglob('AndroidManifest.xml'):
            self.assertFalse(any(e.tag.startswith('uses-permission') for e in ET.parse(manifest).getroot()))
        ns = '{http://schemas.android.com/apk/res/android}'
        app = ET.parse(ROOT/'app/src/main/AndroidManifest.xml').getroot().find('application')
        self.assertEqual(app.get(ns+'allowBackup'), 'false')

    def test_nueve_modos_con_menu(self):
        f = MAIN/'kotlin/com/campusdigital/feature/historia'
        menu = (f/'PantallaRetosMemoria.kt').read_text()
        for key in ('huellas','detective','conexiones','JuegoMemoriaI.entries','JuegoMemoriaII.entries'):
            self.assertIn(key, menu)
        for name in ('PantallaHuellasMemoria','PantallaDetectiveMemoria','PantallaConexionesMemoria','PantallaJuegoAdicionalMemoria','PantallaJuegoCriticoMemoria'):
            src = (f/(name+'.kt')).read_text()
            self.assertIn('AlmacenAndroidMemoria', src)
            self.assertIn('EstadoVisualMemoria.VACIO', src)
            self.assertNotIn('RepositorioProgresoMemoria', src)

    def test_regresion_jvm_disponible(self):
        here = Path(__file__).resolve().parent
        self.assertGreaterEqual(len(list(here.glob('Test*.kt'))), 16)
        self.assertTrue((here/'regresion_jvm.py').is_file())
