"""Contratos estáticos y de SQLite; no ejecución de Compose ni Kotlin."""
import json
import re
import sqlite3
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
F = ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'

class PracticaMemoriaTest(unittest.TestCase):
    def test_banco_didactico_separado(self):
        modelo = (F/'ModeloPracticaMemoria.kt').read_text()
        self.assertNotIn('CatalogoMemoria', modelo)
        self.assertNotIn('EstadoEditorial', modelo)
        self.assertNotIn('AcontecimientoMemoria', modelo)
        self.assertEqual(len(re.findall(r'ModoPracticaMemoria\.\w+ -> listOf\(',modelo)),9)
        asset = json.loads((ROOT/'feature/historia/src/main/assets/memoria/catalogo_publico.json').read_text())
        acta = json.loads((ROOT/'content/memoria/editorial/autorizaciones_publicas.json').read_text())
        self.assertEqual({e['id'] for e in asset['acontecimientos']},{a['acontecimientoId'] for a in acta['autorizaciones']})

    def test_solo_registro_voluntario(self):
        pantalla=(F/'PantallaPracticaMemoria.kt').read_text()
        self.assertEqual(pantalla.count('progresoLocal.otorgar('),1)
        self.assertIn('Registrar finalización',pantalla)
        self.assertNotIn('progresoLocal.registrar(',pantalla)
        self.assertNotIn('rememberSaveable',pantalla)
        self.assertNotIn('AlmacenAndroidMemoria',pantalla)
        self.assertNotIn('alAbrirDetalle',pantalla)
        self.assertIn('practicasTerminadas(progreso)',(F/'PantallaPasaporteMemoria.kt').read_text())

    def test_persistencia_sello_idempotente(self):
        sql = ROOT/'core/database/src/main/sqldelight/com/campusdigital/core/database'
        qry=re.search(r'insertarSello:\n(.*?;)',(sql/'ProgresoMemoria.sq').read_text(),re.S)[1]
        with tempfile.TemporaryDirectory() as d:
            ruta=Path(d)/'progreso.db'
            with sqlite3.connect(ruta) as db:
                db.executescript((sql/'7.sqm').read_text())
                for t in (100,200):
                    db.execute(qry,('practica_metodo_huellas_v1',t))
            db.close()
            with sqlite3.connect(ruta) as db:
                self.assertEqual(db.execute('SELECT * FROM memoria_sello').fetchall(),[('practica_metodo_huellas_v1',100)])
                self.assertEqual(db.execute('SELECT count(*) FROM memoria_intento').fetchone(),(0,))
                db.execute('DELETE FROM memoria_sello')
            db.close()
            with sqlite3.connect(ruta) as db:
                self.assertEqual(db.execute('SELECT count(*) FROM memoria_sello').fetchone(),(0,))
            db.close()

    def test_menu_y_registro_separados(self):
        menu=(F/'PantallaRetosMemoria.kt').read_text()
        self.assertIn('memoria_retos_practica',menu)
        self.assertIn('memoria_retos_historia',menu)
        self.assertIn('PantallaPracticaMemoria',menu)
        self.assertIn('Retos y prácticas',(F/'PantallaInicioMemoria.kt').read_text())
        self.assertIn('PantallaRetosMemoria(progresoLocal = progreso', (ROOT/'app/src/main/kotlin/com/campusdigital/navegacion/GrafoMemoria.kt').read_text())
