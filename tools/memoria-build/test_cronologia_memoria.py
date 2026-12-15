"""Contratos estáticos de 17.19; el comportamiento del modelo se prueba además en JVM."""
from pathlib import Path
import unittest
ROOT = Path(__file__).resolve().parents[2]
F = ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
class CronologiaMemoriaTest(unittest.TestCase):
    def setUp(self):
        self.ui = (F/'PantallaCronologiaMemoria.kt').read_text()
        self.modelo = (F/'ModeloCronologiaMemoria.kt').read_text()
        self.grafo = (ROOT/'app/src/main/kotlin/com/campusdigital/navegacion/GrafoMemoria.kt').read_text()
    def test_ruta_activa(self):
        self.assertIn('CRONOLOGIAS("historia/cronologias", "Cronologías", true)', (F/'SeccionMemoria.kt').read_text())
        self.assertIn('SeccionMemoria.CRONOLOGIAS -> PantallaCronologiaMemoria', self.grafo)
    def test_lista_y_estado_restaurable(self):
        self.assertIn('rememberLazyListState()', self.ui)
        self.assertIn('LazyColumn(state = lista', self.ui)
        self.assertIn('key = { "evento_${it.id.valor}" }', self.ui)
        self.assertEqual(self.ui.count('by rememberSaveable'), 4)
    def test_tres_filtros_y_limpieza(self):
        for etiqueta in ('Territorio', 'Década', 'Tema'):
            self.assertIn(f'SelectorCronologia("{etiqueta}"', self.ui)
        self.assertIn('FiltrosCronologia(territorio, periodo, tema)', self.ui)
        self.assertIn('Limpiar filtros', self.ui)
    def test_precision_sin_fecha_inventada(self):
        self.assertIn('Text(evento.fecha.etiqueta', self.ui)
        self.assertIn('descripcionPrecisionCronologia(evento.fecha)', self.ui)
        self.assertIn('Fecha sin determinar', self.modelo)
        self.assertIn('Fecha aproximada', self.modelo)
        self.assertIn('ordenCronologicoMemoria', self.modelo)
    def test_publicacion_y_estados(self):
        self.assertIn('EstadoEditorial.APROBADO', self.modelo)
        for estado in ('CARGANDO','ERROR','VACIO','SIN_RESULTADOS'):
            self.assertIn(f'EstadoVisualMemoria.{estado}', self.ui)
        self.assertIn('AlmacenAndroidMemoria(contexto)', self.ui)
    def test_seleccion_y_retorno(self):
        self.assertIn('resultados.none { it.id.valor == seleccionadoId }', self.ui)
        self.assertIn('alAbrirAtlas(evento.id)', self.ui)
        self.assertIn('entrada.savedStateHandle["memoria_acontecimiento"] = id.valor', self.grafo)
        self.assertIn('desdeCronologia = true', self.grafo)
        self.assertIn('controlador.popBackStack()', self.grafo)
    def test_accesibilidad_estatica(self):
        self.assertIn('heading()', self.ui)
        self.assertIn('LiveRegionMode.Polite', self.ui)
        self.assertIn('sizeIn(minHeight = 48.dp)', self.ui)
        self.assertIn('FiltroMemoria(if (seleccionado)', self.ui)
    def test_no_red_no_progreso(self):
        for texto in ('http','progresoLocal','NavigationBar(', 'NavHost('):
            self.assertNotIn(texto, self.ui)
if __name__ == '__main__': unittest.main()
