"""Contratos estáticos 17.22; no sustituyen pruebas Android."""
import json, unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
F = ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
class RutasMemoriaTest(unittest.TestCase):
    def setUp(self):
        self.modelo=(F/'ModeloRutasMemoria.kt').read_text()
        self.ui=(F/'PantallaRutasMemoria.kt').read_text()
        self.grafo=(ROOT/'app/src/main/kotlin/com/campusdigital/navegacion/GrafoMemoria.kt').read_text()
    def test_publicacion(self):
        for t in ('EstadoEditorial.APROBADO','detalle(it.id)','vinculo.afirmacionId','aprobadas[concepto.fuenteId]','pasos.isEmpty()'): self.assertIn(t,self.modelo)
    def test_fuentes(self):
        for t in ('dato.fuente.referenciaApa','etiquetaEvidencia','e.evidencia.localizador','e.fuente.referenciaApa','etiquetaAfirmacion'): self.assertIn(t,self.ui)
    def test_acceso_libre(self):
        self.assertIn('items(capitulosLecturaMemoria',self.ui)
        self.assertIn('Puedes abrir cualquier capítulo',self.ui)
        self.assertIn('items(abierta.pasos',self.ui)
    def test_nota_temporal(self):
        nota=self.ui.split('private fun ReflexionTemporalMemoria',1)[1]
        self.assertIn('remember(clave)',nota)
        for t in ('rememberSaveable','progresoLocal','Log.','Intent','Clipboard'): self.assertNotIn(t,nota)
        self.assertIn('Borrar nota',nota)
    def test_progreso_optativo(self):
        self.assertIn('var habilitar by remember { mutableStateOf(false) }',self.ui)
        self.assertIn('if (habilitar && capitulosLecturaMemoria.any',self.ui)
        self.assertIn('TipoContenidoMemoria.LECTURA',self.ui)
        self.assertEqual(self.ui.count('progresoLocal.explorar('),1)
        self.assertNotIn('progresoLocal',self.ui.split('fun ContenidoRutasMemoria',1)[1].split('fun PantallaLecturasMemoria',1)[0])
    def test_editorial_retenido(self):
        doc=json.loads((ROOT/'content/memoria/editorial/marco_manuscrito_17_13.json').read_text())
        self.assertFalse(doc['publicable']); self.assertEqual(len(doc['rutas']),6)
        self.assertFalse(doc['ampliacionProblematicas']['publicable'])
        public=json.loads((ROOT/'feature/historia/src/main/assets/memoria/catalogo_publico.json').read_text())
        self.assertEqual(public['conceptos'],[])
        self.assertNotIn('marco_manuscrito_17_13',self.ui+self.modelo)
    def test_navegacion(self):
        for t in ('SeccionMemoria.LECTURAS -> PantallaLecturasMemoria','SeccionMemoria.RUTAS -> PantallaRutasMemoria','historia/detalle/${id.valor}'): self.assertIn(t,self.grafo)
        secciones=(F/'SeccionMemoria.kt').read_text()
        self.assertIn('"Lecturas", true',secciones); self.assertIn('"Rutas temáticas", true',secciones)
    def test_estados(self):
        for t in ('EstadoVisualMemoria.CARGANDO','EstadoVisualMemoria.ERROR','EstadoVisualMemoria.VACIO','rememberLazyListState()','rememberSaveable'): self.assertIn(t,self.ui)
        self.assertIn('RepositorioMemoria(AlmacenAndroidMemoria(contexto))',self.ui)
if __name__=='__main__': unittest.main()
