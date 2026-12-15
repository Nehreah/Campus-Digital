"""Contratos de local-first y reapertura de SQLite en copias de prueba, no Android."""
import json
import sqlite3
import tempfile
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
class RecuperacionLocalTest(unittest.TestCase):
    def texto(self, ruta):
        return (ROOT/ruta).read_text()

    def test_configuraciones_independientes_y_sin_destinos_de_prueba(self):
        for familia in ('noticias','horarios','actualizaciones'):
            j=json.loads(self.texto(f'app/src/main/assets/{familia}/configuracion_remota.json'))
            self.assertEqual(j,dict(habilitado=False,origenes=[],claves_hex={}))
        cfg=self.texto('app/src/main/kotlin/com/campusdigital/datos/ConfiguracionRemotaLocal.kt')
        self.assertIn('return ConfiguracionRemotaLocal(emptyList(), claves)',cfg)
        self.assertIn('hex !in clavesPrueba',cfg)
        app=self.texto('app/src/main/kotlin/com/campusdigital/AplicacionCampusDigital.kt')
        self.assertIn('else componente.programadorFeed.cancelar()',app)

    def test_copia_redundante_verificada_no_usa_etag(self):
        for familia, clase, nombre in (('feed','CacheLocalFeed','feed'),('horario','CacheHorarioFirmado','horario')):
            s=self.texto(f'core/data/src/main/kotlin/com/campusdigital/core/data/{familia}/{clase}.kt')
            self.assertIn(f'"{nombre}.respaldo"',s)
            self.assertIn('respaldarAtomicoLocal(',s)
            self.assertIn('etag.takeUnless { recuperado }',s)
            self.assertIn('leerPaquete(',s)
            self.assertIn('verificar',s)

    def test_vencidos_no_son_vigentes_ni_notificados(self):
        v=self.texto('core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/feed/ValidadorDeFeed.kt')
        self.assertIn('permitirExpiradoGuardado: Boolean = false',v)
        self.assertIn('ahoraEpochSeg >= feed.expiraEpochSeg) emptyList()',v)
        s=self.texto('core/data/src/main/kotlin/com/campusdigital/core/data/feed/SincronizadorDeFeed.kt')
        self.assertIn('nuevas.filter { it in ValidadorDeFeed.filtrarVigentes',s)
        self.assertIn('feed.version < previo.feed.version',s)
        ui=self.texto('feature/feed/src/main/kotlin/com/campusdigital/feature/feed/TarjetaEntradaFeed.kt')
        self.assertIn('Aviso archivado · no vigente',ui)
        self.assertIn('entrada.enlace.takeUnless { archivada }',ui)

    def test_bloques_manuales_no_resetean_datos(self):
        base='core/security/src/main/kotlin/com/campusdigital/core/security/preferencias/'
        self.assertNotIn('ReplaceFileCorruptionHandler',self.texto(base+'PreferenciasDeSeguridadFabrica.kt'))
        self.assertNotIn('emit(emptyPreferences())',self.texto(base+'AlmacenDeHorarioManualDataStore.kt'))
        self.assertIn('errorLecturaManual = true',self.texto('feature/horario/src/main/kotlin/com/campusdigital/feature/horario/PantallaHorario.kt'))

    def test_bases_locales_y_reapertura(self):
        origen=ROOT/'core/database/src/main/sqldelight/databases/8.db'
        with tempfile.TemporaryDirectory() as d:
            copia=Path(d)/'copia.db'
            a=sqlite3.connect(origen.as_uri()+'?mode=ro',uri=True)
            b=sqlite3.connect(copia)
            try:
                self.assertEqual(a.execute('PRAGMA integrity_check').fetchone(),('ok',))
                a.backup(b)
                b.execute("INSERT INTO perfil(nombre) VALUES ('Fixture local')")
                b.execute("INSERT INTO memoria_sello VALUES ('practica_metodo_huellas_v1', 1)")
                b.commit()
            finally: a.close(); b.close()
            b=sqlite3.connect(copia)
            try:
                self.assertEqual(b.execute('SELECT nombre FROM perfil').fetchone(),('Fixture local',))
                self.assertEqual(b.execute('SELECT sello_id FROM memoria_sello').fetchone(),('practica_metodo_huellas_v1',))
            finally: b.close()
        campus=ROOT/'content/campus/precargado/campus/campus.db'
        b=sqlite3.connect(campus.as_uri()+'?mode=ro',uri=True)
        try:
            self.assertEqual(b.execute('PRAGMA integrity_check').fetchone(),('ok',))
            self.assertGreater(b.execute('SELECT COUNT(*) FROM edificios').fetchone()[0],0)
        finally: b.close()
