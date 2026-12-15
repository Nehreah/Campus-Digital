"""Contratos estáticos del motor; las pruebas de comportamiento son Kotlin."""
import unittest
from pathlib import Path
ROOT = Path(__file__).resolve().parents[2]
DOM = ROOT/'core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/memoria/MotorEducativoMemoria.kt'
BANCO = ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia/BancoRetosMemoria.kt'
class MotorEducativoTest(unittest.TestCase):
    def setUp(self): self.codigo=DOM.read_text(); self.banco=BANCO.read_text()
    def test_dominio_puro(self):
        for s in ('import android','import java.','Random(','System.currentTimeMillis','http://','https://','DataStore','SharedPreferences'): self.assertNotIn(s,self.codigo)
    def test_banco_vacio(self):
        self.assertIn('preguntas = emptyList()',self.banco); self.assertNotIn('PreguntaEducativa(',self.banco)
    def test_revision(self):
        for s in ('revisionAfirmacion','revisionFuente','revisionEvidencia','revisionCatalogo','EstadoEditorial.APROBADO','PapelEvidencia.RESPALDA'): self.assertIn(s,self.codigo)
    def test_determinismo(self):
        for s in ('VERSION_MOTOR','semilla','2166136261u','16777619u','.thenBy { it.id.valor }'): self.assertIn(s,self.codigo)
    def test_privacidad(self):
        for s in ('ProgresoMemoria','Log.','telemetria','val puntuacion','var puntuacion','val cronometro','var cronometro'): self.assertNotIn(s,self.codigo+self.banco)
    def test_respuesta_y_fuente(self):
        for s in ('opcion in p.correctas','p.explicacion','entrada.cita','referenciaApa','localizador','fun repetir()','fun pista('): self.assertIn(s,self.codigo)
    def test_ruta_estable(self):
        self.assertIn('RETOS("historia/retos", "Retos", true)',(BANCO.parent/'SeccionMemoria.kt').read_text())
    def test_fixtures_fuera_apk(self):
        self.assertTrue((ROOT/'tools/memoria-build/TestMotorEducativoMemoria.kt').exists()); self.assertNotIn('Fuente ficticia',self.codigo+self.banco)
if __name__=='__main__': unittest.main()
