"""Contratos estáticos de 17.30; no sustituyen Android."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
F = ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
D = ROOT/'core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/memoria/JuegosAdicionalesMemoria.kt'
class JuegosAdicionalesTest(unittest.TestCase):
    def setUp(self):
        self.dom=D.read_text(); self.ui=(F/'PantallaJuegoAdicionalMemoria.kt').read_text(); self.banco=(F/'BancoJuegosAdicionalesMemoria.kt').read_text(); self.menu=(F/'PantallaRetosMemoria.kt').read_text()
    def test_tres_modos(self):
        for t in ('FRAGMENTOS','EPOCA','PARALELAS'): self.assertIn(t,self.dom); self.assertIn(t,self.banco)
        self.assertIn('PantallaJuegoAdicionalMemoria',self.menu)
    def test_bancos_vacios(self):
        self.assertEqual(self.banco.count('= emptyList()'),3)
    def test_fragmento(self):
        for t in ('ficha.prefijo + ficha.respuesta + ficha.sufijo != a.texto','no es una cita literal','p.correctas.size != 1'): self.assertIn(t,self.dom)
    def test_decada(self):
        for t in ('fecha.aproximada','a / 10 != b / 10','correcta != idDecada(d)','Fecha documentada:'): self.assertIn(t,self.dom)
    def test_paralelas(self):
        for t in ('revisionRelacion','r.fuenteIds.toSet()','respaldoDestino','MotorEducativoMemoria.iniciar','citaDestino'): self.assertIn(t,self.dom)
        for t in ('paralelo.citaDestino.referenciaApa','paralelo.citaDestino.localizador','La asociación no demuestra causalidad'): self.assertIn(t,self.ui)
    def test_accesibilidad_y_repeticion(self):
        for t in ('sesion.pista','sesion.responder','Repetir ficha','Reiniciar sesión','Otra sesión','heightIn(min = 48.dp)','EstadoVisualMemoria.VACIO','EstadoVisualMemoria.ERROR','EstadoVisualMemoria.CARGANDO'): self.assertIn(t,self.ui)
    def test_zorrito(self):
        for t in ('ZorritoPixel(','ESPERA','PISTA','HALLAZGO','REFLEXION','movimientoReducido = true'): self.assertIn(t,self.ui)
    def test_privacidad(self):
        for t in ('rememberSaveable','DataStore','SharedPreferences','Log.','RepositorioProgresoMemoria','http://','https://'): self.assertNotIn(t,self.dom+self.ui+self.banco)
if __name__=='__main__': unittest.main()
