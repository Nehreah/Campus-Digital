import json
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[2]

class LocalFirstTest(unittest.TestCase):
    def text(self,s): return (ROOT/s).read_text()
    def test_almacenes_separados(self):
        app=self.text('app/src/main/kotlin/com/campusdigital/datos/FeedApp.kt')
        self.assertIn('File(contexto.filesDir, "feed_cache")',app)
        self.assertIn('File(contexto.filesDir, "horarios_cache")',app)
        h=self.text('core/data/src/main/kotlin/com/campusdigital/core/data/horario/CacheHorarioFirmado.kt')
        f=self.text('core/data/src/main/kotlin/com/campusdigital/core/data/feed/CacheLocalFeed.kt')
        self.assertIn('File(directorioBase, periodo.clave)',h)
        self.assertIn('"horario.activo"',h)
        self.assertIn('"feed.activo"',f)
        self.assertIn('escribirAtomicoLocal(activo)',h)
        self.assertIn('escribirAtomicoLocal(archivoActivo)',f)

    def test_actualizacion_remota_horario_config_separada(self):
        m=json.loads(self.text('app/src/main/assets/horarios/configuracion_remota.json'))
        self.assertEqual(m,dict(habilitado=False,origenes=[],claves_hex={}))
        s=self.text('app/src/main/kotlin/com/campusdigital/datos/FeedApp.kt').split('fun crearSincronizadorHorario(')[1].split('fun esWifiActivo')[0]
        self.assertIn('ConfiguracionHorarios.leer(contexto)',s)
        self.assertNotIn('origenesPorDefecto',s)
        self.assertNotIn('clavesPublicas()',s)

    def test_instalacion_sin_sobrescritura_directa(self):
        t=self.text('core/data/src/main/kotlin/com/campusdigital/core/data/local/ArchivoAtomicoLocal.kt')
        self.assertIn('archivo.fd.sync()',t)
        self.assertIn('StandardCopyOption.ATOMIC_MOVE',t)
        self.assertNotIn('destino.writeBytes',t)
        self.assertIn('File.createTempFile',t)

    def test_consulta_horario_no_depende_red(self):
        s=self.text('app/src/main/kotlin/com/campusdigital/di/ComponenteApp.kt')
        self.assertIn('obtenerConRespaldo(periodo, intentarRed = false)',s)
        self.assertIn('suspend fun actualizarHorario',s)

if __name__=='__main__': unittest.main()
