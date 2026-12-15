"""Contratos estáticos; no acreditan la ejecución de Compose."""
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
F=ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
D=ROOT/'core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/memoria/DetectiveDeArchivo.kt'
class DetectiveTest(unittest.TestCase):
    def setUp(self):
        self.dom=D.read_text();self.ui=(F/'PantallaDetectiveMemoria.kt').read_text();self.banco=(F/'BancoDetectiveMemoria.kt').read_text();self.menu=(F/'PantallaRetosMemoria.kt').read_text()
    def test_banco_vacio(self): self.assertIn('expedientesPublicos: List<ExpedienteDetective> = emptyList()',self.banco)
    def test_identificacion(self):
        for t in ('TipoAfirmacion.HECHO','p.correctas != setOf(a.acontecimientoId)','revisionesEventos.keys','o.texto != e.titulo','MotorEducativoMemoria.iniciar'): self.assertIn(t,self.dom)
    def test_medio(self):
        for t in ('DerechosMedio.AUTORIZADO','DerechosMedio.DOMINIO_PUBLICO','m.revision.numero != r.revisionMedio','m.fuenteId != p.fuenteId','${m.alt}'): self.assertIn(t,self.dom)
    def test_pistas_y_controles(self):
        for t in ('sesion.pista','sesion.responder','detective_opcion_','Repetir expediente','Reiniciar sesión','Otra sesión','heightIn(min = 48.dp)'): self.assertIn(t,self.ui)
    def test_fuentes(self):
        for t in ('r.cita.referenciaApa','r.cita.localizador','alAbrirDetalle(r.cita.acontecimientoId)'): self.assertIn(t,self.ui)
    def test_zorrito(self):
        for t in ('ZorritoPixel(','ESPERA','PISTA','HALLAZGO','REFLEXION','movimientoReducido = true'): self.assertIn(t,self.ui)
    def test_privacidad(self):
        for t in ('rememberSaveable','DataStore','SharedPreferences','Log.','RepositorioProgresoMemoria','http://','https://'): self.assertNotIn(t,self.dom+self.ui+self.banco)
    def test_menu_y_estados(self):
        for t in ('PantallaHuellasRetosMemoria','PantallaDetectiveMemoria','BackHandler'): self.assertIn(t,self.menu)
        for t in ('EstadoVisualMemoria.VACIO','EstadoVisualMemoria.ERROR','EstadoVisualMemoria.CARGANDO'): self.assertIn(t,self.ui)
if __name__=='__main__': unittest.main()
