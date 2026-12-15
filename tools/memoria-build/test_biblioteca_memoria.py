"""Contratos estáticos 17.21; no sustituyen ejecución Android."""
import unittest, json
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
F = ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
class BibliotecaMemoriaTest(unittest.TestCase):
    def setUp(self):
        self.ui = (F/'PantallaBibliotecaMemoria.kt').read_text()
        self.modelo = (F/'ModeloBibliotecaMemoria.kt').read_text()
        self.detalle = (F/'PantallaDetalleMemoria.kt').read_text()
        self.grafo = (ROOT/'app/src/main/kotlin/com/campusdigital/navegacion/GrafoMemoria.kt').read_text()
    def test_filtros(self):
        for t in ('Normalizer.Form.NFD','f.autor','f.anio','f.sinAnio','f.tipo','f.territorio','f.fuenteId'): self.assertIn(t,self.modelo)
        for t in ('SelectorBiblioteca("Año"','SelectorBiblioteca("Tipo"','SelectorBiblioteca("Territorio"','memoria_biblioteca_autor','Limpiar filtros'): self.assertIn(t,self.ui)
    def test_editorial(self):
        for t in ('EstadoEditorial.APROBADO','PapelEvidencia.RESPALDA','it.localizador.isNotBlank()','eventosConDetalle','distinctBy'): self.assertIn(t,self.modelo)
        self.assertIn('No son una síntesis integral',self.ui)
    def test_apa(self):
        self.assertIn('portapapeles.setText(AnnotatedString(s.referenciaApa))',self.ui)
    def test_enlaces(self):
        for t in ('uri.scheme != "https"','uri.userInfo != null','uri.port != -1','fuente.urlOriginal'): self.assertIn(t,self.modelo)
        for t in ('Dominio original:','AlertDialog','Intent.ACTION_VIEW','ActivityNotFoundException'): self.assertIn(t,self.ui)
        self.assertNotIn('WebView',self.ui)
    def test_navegacion_cruzada(self):
        for t in ('SeccionMemoria.BIBLIOTECA ->','memoria_fuente','fuenteInicial = fuente','RUTA_DETALLE_MEMORIA','alAbrirFuente ='): self.assertIn(t,self.grafo)
        self.assertIn('alAbrirFuente(fuente.id)',self.detalle)
        self.assertIn('alAbrirDetalle(evento.id)',self.ui)
    def test_estados(self):
        for t in ('EstadoVisualMemoria.CARGANDO','EstadoVisualMemoria.ERROR','EstadoVisualMemoria.VACIO','EstadoVisualMemoria.SIN_RESULTADOS','LiveRegionMode.Polite','rememberLazyListState()','rememberSaveable'): self.assertIn(t,self.ui)
    def test_offline_privado(self):
        self.assertIn('RepositorioMemoria(AlmacenAndroidMemoria(contexto))',self.ui)
        for t in ('progresoLocal','WebView','NavHost(', 'INTERNET'): self.assertNotIn(t,self.ui)
        c=json.loads((ROOT/'feature/historia/src/main/assets/memoria/catalogo_publico.json').read_text())
        self.assertEqual(c['fuentes'],[])
    def test_acceso_disponible(self):
        self.assertIn('BIBLIOTECA("historia/biblioteca", "Biblioteca", true)',(F/'SeccionMemoria.kt').read_text())
if __name__ == '__main__': unittest.main()
