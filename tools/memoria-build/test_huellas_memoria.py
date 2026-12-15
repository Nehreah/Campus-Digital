"""Contratos estáticos; no sustituyen pruebas de gestos ni accesibilidad Android."""
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
F=ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
D=ROOT/'core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/memoria/HuellasDelTiempo.kt'
class HuellasTest(unittest.TestCase):
    def setUp(self): self.dom=D.read_text(); self.ui=(F/'PantallaHuellasMemoria.kt').read_text(); self.banco=(F/'BancoHuellasMemoria.kt').read_text()
    def test_banco_vacio(self): self.assertIn('bancoFechasPublico: List<FechaRevisadaHuellas> = emptyList()',self.banco)
    def test_revision_fecha(self):
        for t in ('evento.fecha != r.fecha','revisionEvento','revisionAfirmacion','revisionFuente','revisionEvidencia','TipoAfirmacion.HECHO','PapelEvidencia.RESPALDA'): self.assertIn(t,self.dom)
    def test_precision(self):
        for t in ('fecha.aproximada','fecha.fin != null','compatibles','a.maximo < b.minimo','a.minimo == a.maximo'): self.assertIn(t,self.dom)
    def test_gestos_y_botones(self):
        for t in ('detectDragGesturesAfterLongPress','moverActual(1)','moverActual(-1)','huellas_subir_','huellas_bajar_','heightIn(min = 48.dp)'): self.assertIn(t,self.ui)
    def test_repeticion(self):
        for t in ('sesion.comprobar(orden)','orden = sesion.ordenInicial','Otra sesión','resultado = null'): self.assertIn(t,self.ui)
    def test_fuentes_y_detalle(self):
        for t in ('e.cita.referenciaApa','e.cita.localizador','alAbrirDetalle(e.tarjeta.id)'): self.assertIn(t,self.ui)
    def test_privacidad(self):
        for t in ('rememberSaveable','DataStore','SharedPreferences','Log.','RepositorioProgresoMemoria','http://','https://'): self.assertNotIn(t,self.dom+self.ui+self.banco)
    def test_grafo_y_vacio(self):
        self.assertIn('SeccionMemoria.RETOS -> PantallaRetosMemoria', (ROOT/'app/src/main/kotlin/com/campusdigital/navegacion/GrafoMemoria.kt').read_text())
        for t in ('EstadoVisualMemoria.VACIO','EstadoVisualMemoria.ERROR','EstadoVisualMemoria.CARGANDO'): self.assertIn(t,self.ui)
if __name__=='__main__': unittest.main()
