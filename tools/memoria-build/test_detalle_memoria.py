"""Contratos estáticos de 17.20; no equivalen a una prueba de Compose."""
import unittest, json
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
F = ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
class DetalleMemoriaTest(unittest.TestCase):
    def setUp(self):
        self.ui = (F/'PantallaDetalleMemoria.kt').read_text()
        self.model = (F/'ModeloDetalleMemoria.kt').read_text()
        self.atlas = (F/'PantallaHistoria.kt').read_text()
        self.grafo = (ROOT/'app/src/main/kotlin/com/campusdigital/navegacion/GrafoMemoria.kt').read_text()
    def test_ruta(self):
        for t in ('historia/detalle/{id}', 'runCatching { IdMemoria(it) }', 'controlador.currentBackStackEntry == entrada', 'controlador.popBackStack()'): self.assertIn(t,self.grafo)
        self.assertIn('alAbrirDetalle(evento.id)',self.atlas)
    def test_lista(self):
        for x in (self.ui,self.atlas): self.assertIn('rememberLazyListState()',x)
        self.assertIn('VolverMemoria(alVolver',self.ui)
    def test_evidencia(self):
        self.assertIn('PapelEvidencia.RESPALDA',self.model)
        for t in ('respaldo.evidencia.localizador','respaldo.fuente.referenciaApa','etiquetaEvidencia(respaldo.evidencia.papel)'): self.assertIn(t,self.ui)
    def test_aprobacion(self):
        for t in ('EstadoEditorial.APROBADO','DerechosMedio.AUTORIZADO','DerechosMedio.DOMINIO_PUBLICO','if (textos.none'): self.assertIn(t,self.model)
    def test_secciones(self):
        for t in ('Contexto y relevancia','Archivo visual','Acontecimientos relacionados','Referencias bibliográficas','descripcionPrecisionCronologia(evento.fecha)','for (tipo in TipoAfirmacion.entries)'): self.assertIn(t,self.ui)
    def test_progreso(self):
        for t in ('progresoLocal.marcar','progresoLocal.explorar','habilitado && !explorado','errorProgreso'): self.assertIn(t,self.ui)
    def test_offline(self):
        for t in ('AlmacenAndroidMemoria(contexto)','EstadoVisualMemoria.CARGANDO','EstadoVisualMemoria.ERROR','EstadoVisualMemoria.NO_DISPONIBLE','heading()'): self.assertIn(t,self.ui)
        for t in ('http','WebView','NavHost('): self.assertNotIn(t,self.ui)
    def test_catalogo_intacto(self):
        c=json.loads((ROOT/'feature/historia/src/main/assets/memoria/catalogo_publico.json').read_text())
        for k in ('acontecimientos','medios','relaciones'): self.assertEqual(c[k],[])
        self.assertIn('pendiente de habilitación del paquete multimedia',self.ui)
if __name__ == '__main__': unittest.main()
