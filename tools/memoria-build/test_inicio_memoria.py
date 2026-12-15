"""Contratos estáticos de 17.18, no pruebas de renderizado."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
F = ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
class InicioMemoriaTest(unittest.TestCase):
    def setUp(self):
        self.inicio = (F/'PantallaInicioMemoria.kt').read_text()
        self.modelo = (F/'ModeloInicioMemoria.kt').read_text()
        self.atlas = (F/'PantallaHistoria.kt').read_text()
        self.grafo = (ROOT/'app/src/main/kotlin/com/campusdigital/navegacion/GrafoMemoria.kt').read_text()
    def test_portada_y_recurso_existente(self):
        self.assertIn('R.drawable.memoria_fox_editorial_explorer',self.inicio)
        self.assertTrue((ROOT/'feature/historia/src/main/res/drawable/memoria_fox_editorial_explorer.xml').exists())
        self.assertIn('TemaMemoria',self.inicio)
        self.assertIn('LazyColumn',self.inicio)
        self.assertNotIn('NavigationBar(',self.inicio)
    def test_tres_territorios(self):
        for t in ('CALI_UNIVALLE','COLOMBIA','AMERICA_LATINA'):
            self.assertIn(t,self.inicio)
            self.assertIn(t,self.modelo)
        self.assertIn('SeleccionAtlas(territorio = territorio)',self.inicio)
        self.assertIn('territorio = territorio',self.atlas)
    def test_consulta_limitada_y_transferida(self):
        self.assertIn('it.take(256)',self.inicio)
        self.assertIn('rememberSaveable',self.inicio)
        self.assertIn('seleccionInicial.consulta',self.atlas)
        self.assertIn('FiltroMemoria(texto = consulta, territorio = territorio)',self.atlas)
    def test_reanudar_no_publica_contenido(self):
        self.assertIn('EstadoEditorial.APROBADO',self.modelo)
        self.assertIn('TipoContenidoMemoria.ACONTECIMIENTO',self.modelo)
        self.assertIn('it.contenido.id in porId',self.modelo)
        self.assertIn('ultimo?.let',self.inicio)
        self.assertIn('it.id.valor == acontecimientoId',self.atlas)
    def test_errores_independientes(self):
        self.assertIn('LaunchedEffect(progresoLocal, recarga)',self.inicio)
        self.assertIn('LaunchedEffect(repositorio, recarga)',self.inicio)
        self.assertIn('Puedes explorar sin él',self.inicio)
        self.assertIn('EstadoVisualMemoria.ERROR',self.inicio)
        self.assertIn('EstadoVisualMemoria.VACIO',self.inicio)
    def test_parametros_no_cambian_ruta(self):
        for key in ('memoria_consulta','memoria_territorio','memoria_acontecimiento'):
            self.assertIn(f'entrada.savedStateHandle["{key}"]',self.grafo)
            self.assertIn(f'get<String>("{key}")',self.grafo)
        self.assertIn('controlador.navigate(seccion.ruta)',self.grafo)
        self.assertIn('runCatching { IdMemoria(it) }.getOrNull()',self.grafo)
    def test_accesos_y_semantica(self):
        self.assertIn('SeccionMemoria.accesos.filter { it != SeccionMemoria.ATLAS }',self.inicio)
        self.assertIn('En preparación',self.inicio)
        self.assertIn('heading()',self.inicio)
        self.assertIn('sizeIn(minHeight = 48.dp)',self.inicio)
        self.assertIn('Ver todos los acontecimientos',self.atlas)
    def test_no_red_ni_mutacion_del_progreso(self):
        self.assertNotIn('http',self.inicio)
        for operacion in ('explorar','marcar','registrar','otorgar','borrar'):
            self.assertNotIn('progresoLocal.'+operacion,self.inicio)
        self.assertIn('AlmacenAndroidMemoria(contexto)',self.inicio)
        self.assertIn('disponible?.catalogo?.buscar()',self.inicio)
if __name__ == '__main__': unittest.main()
