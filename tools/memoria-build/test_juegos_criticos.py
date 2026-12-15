"""Contratos estáticos de 17.31; no sustituyen compilación Android."""
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
F=ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
D=ROOT/'core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/memoria/JuegosCriticosMemoria.kt'
class JuegosCriticosTest(unittest.TestCase):
    def setUp(self):
        self.dom=D.read_text(); self.ui=(F/'PantallaJuegoCriticoMemoria.kt').read_text(); self.banco=(F/'BancoJuegosCriticosMemoria.kt').read_text(); self.menu=(F/'PantallaRetosMemoria.kt').read_text()
    def test_modos(self):
        for t in ('CLASIFICAR','FUENTES','ANATOMIA'): self.assertIn(t,self.dom); self.assertIn(t,self.banco)
        self.assertIn('PantallaJuegoCriticoMemoria',self.menu); self.assertIn('JuegoMemoriaI.entries',self.menu)
    def test_bancos_vacios(self): self.assertEqual(self.banco.count('= emptyList()'),3)
    def test_clasificacion(self):
        for t in ('TipoAfirmacion.entries','p.correctas != setOf(idTipo(a.tipo))','no depende de una postura política'): self.assertIn(t,self.dom)
    def test_fuentes(self):
        for t in ('PapelEvidencia.RESPALDA','p.correctas != validas','sintesisRevisadas','revisionesEvidencias','e.localizador.isBlank()'): self.assertIn(t,self.dom)
        for t in ('Respalda','Contradice','Contextualiza','Síntesis editorial','enlaceBiblioteca(ref.fuente)','AlertDialog','enlace.dominio'): self.assertIn(t,self.ui)
    def test_anatomia(self):
        for t in ('revisionesVinculos','revisionesFuentesConceptos','aprobados.map','no es un examen de opiniones'): self.assertIn(t,self.dom)
        for t in ('Lecturas documentadas','Lectura elegida','eso no invalida otras lecturas','modo != JuegoMemoriaII.ANATOMIA','r != null && modo == JuegoMemoriaII.ANATOMIA'): self.assertIn(t,self.ui)
    def test_repeticion_y_estados(self):
        for t in ('sesion.pista','sesion.responder','Repetir ficha','Reiniciar sesión','Otra sesión','heightIn(min = 48.dp)','EstadoVisualMemoria.VACIO','EstadoVisualMemoria.ERROR','EstadoVisualMemoria.CARGANDO'): self.assertIn(t,self.ui)
    def test_zorrito(self):
        for t in ('ZorritoPixel(','ESPERA','PISTA','HALLAZGO','REFLEXION','movimientoReducido = true'): self.assertIn(t,self.ui)
    def test_privacidad(self):
        for t in ('rememberSaveable','DataStore','SharedPreferences','Log.','RepositorioProgresoMemoria','http://','https://'): self.assertNotIn(t,self.dom+self.ui+self.banco)
if __name__=='__main__': unittest.main()
