"""Contratos de integración estáticos; no sustituyen pruebas Android."""
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
F=ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
D=ROOT/'core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/memoria/ConexionesVivas.kt'
class ConexionesTest(unittest.TestCase):
    def setUp(self):
        self.dom=D.read_text(); self.ui=(F/'PantallaConexionesMemoria.kt').read_text(); self.menu=(F/'PantallaRetosMemoria.kt').read_text()
    def test_editorial(self):
        for t in ('EstadoEditorial.APROBADO','aprobado(it.revision)','PapelEvidencia.RESPALDA','a.acontecimientoId != evento.id','it.localizador.isNotBlank()','singleOrNull()'): self.assertIn(t,self.dom)
    def test_alternativas(self):
        for t in ('ronda.conexiones.any','idsDocumentados','seleccion.map','ronda.tarjeta.opciones.none'): self.assertIn(t,self.dom)
    def test_citas(self):
        for t in ('tarjeta.referenciaConcepto','e.explicacion','e.tipo','e.referenciaApa','e.localizador','alAbrirDetalle(conexion.evento.id)'): self.assertIn(t,self.ui)
    def test_no_causalidad(self):
        for t in ('Una asociación no demuestra causalidad','no es necesariamente falsa','No hay una conexión aprobada'): self.assertIn(t,self.ui)
    def test_lista_tarjetas(self):
        for t in ('Cambiar a lista','Cambiar a tarjetas','chunked(2)','heightIn(min = 48.dp)','conexiones_opcion_'): self.assertIn(t,self.ui)
    def test_repeticion(self):
        for t in ('Repetir conexión','Reiniciar sesión','Otra sesión','Siguiente concepto'): self.assertIn(t,self.ui)
    def test_privacidad(self):
        for t in ('rememberSaveable','DataStore','SharedPreferences','Log.','RepositorioProgresoMemoria','http://','https://'): self.assertNotIn(t,self.dom+self.ui)
    def test_menu_y_estados(self):
        for t in ('PantallaConexionesMemoria','PantallaDetectiveMemoria','PantallaHuellasRetosMemoria','BackHandler'): self.assertIn(t,self.menu)
        for t in ('EstadoVisualMemoria.VACIO','EstadoVisualMemoria.ERROR','EstadoVisualMemoria.CARGANDO','RepositorioMemoria'): self.assertIn(t,self.ui)
if __name__=='__main__': unittest.main()
