"""Contratos estáticos; el mapa nativo y la carga de bitmap requieren Android."""
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
F=ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
C=ROOT/'feature/campus/src/main/kotlin/com/campusdigital/feature/campus'
class MapaHistoricoTest(unittest.TestCase):
    def setUp(self):
        self.modelo=(F/'ModeloMapaHistorico.kt').read_text()
        self.ui=(F/'PantallaArchivoVisual.kt').read_text()
        self.mapa=(C/'MapaHistoricoCampus.kt').read_text()
    def test_lugares(self):
        for s in ('ubicacionPublicaConfirmada','fuentesPublicas[l.fuenteId]','detalle(it.id)','vinculosLugares.groupBy','lat.isFinite()'): self.assertIn(s,self.modelo)
    def test_pares_explicitos(self):
        for s in ('ParVisualRevisado','unicos[p.id] != 1','p.anioAntes >= p.anioDespues','p.localizador.isBlank()','antes.medio.acontecimientoId !in ids','antes.medio.sha256 == despues.medio.sha256'): self.assertIn(s,self.modelo)
    def test_distribucion(self):
        for s in ('hashesVisualesDistribuibles: Set<String> = emptySet()','paresVisualesPublicados: List<ParVisualRevisado> = emptyList()','m.sha256 in hashes','DerechosMedio.AUTORIZADO'): self.assertIn(s,self.modelo)
        for s in ('600 * 1024 + 1','require(hash == m.sha256)','inJustDecodeBounds','outMimeType == "image/webp"','contexto.assets.open(m.rutaLocal)'): self.assertIn(s,self.ui)
    def test_mapa_local(self):
        for s in ('cargarMapa(contexto.applicationContext)','VistaPlanoCampus(contexto, datos)','vista.marcadores','it.latitud in b.sur..b.norte','it.longitud in b.oeste..b.este','vista.alSeleccionar','onDispose','© OpenStreetMap contributors · ODbL'): self.assertIn(s,self.mapa)
        self.assertNotIn('org.maplibre', self.mapa)
        self.assertNotIn('implementation(libs.maplibre.android)', (ROOT/'feature/campus/build.gradle.kts').read_text())
    def test_sin_ubicacion(self):
        for s in ('requestPermissions','rememberLauncherForActivityResult','obtenerUbicacionCampus','http://','https://','SharedPreferences','DataStore','Log.'): self.assertNotIn(s,self.ui+self.mapa)
    def test_indice(self):
        for s in ('Índice de lugares','items(visibles','nombreTerritorioMemoria','s.fuente.referenciaApa','alAbrirDetalle(e.id)','rememberSaveable','rememberLazyListState','minHeight = 48.dp'): self.assertIn(s,self.ui)
    def test_ruta(self):
        self.assertIn('ARCHIVO("historia/archivo", "Archivo", true)',(F/'SeccionMemoria.kt').read_text())
        self.assertIn('SeccionMemoria.ARCHIVO -> PantallaArchivoVisual',(ROOT/'app/src/main/kotlin/com/campusdigital/navegacion/GrafoMemoria.kt').read_text())
        self.assertIn('implementation(project(":feature:campus"))',(ROOT/'feature/historia/build.gradle.kts').read_text())
    def test_atribucion(self):
        for s in ('c.par.fundamento','c.fuente.referenciaApa','c.par.localizador','Text(m.alt); Text(m.pie)','m.autor','m.licencia','dato.fuente.referenciaApa','Cartografía'):
            self.assertIn(s,self.ui+self.mapa)
if __name__=='__main__': unittest.main()
