"""Contratos estáticos de 17.27; no sustituyen Android/SQLCipher."""
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
F=ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
D=ROOT/'core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/memoria/ArchivoVivo.kt'
class ArchivoVivoTest(unittest.TestCase):
    def setUp(self):
        self.dom=D.read_text(); self.ui=(F/'PantallaPasaporteMemoria.kt').read_text(); self.modelo=(F/'ModeloArchivoVivo.kt').read_text()
        self.grafo=(ROOT/'app/src/main/kotlin/com/campusdigital/navegacion/GrafoMemoria.kt').read_text()
    def test_catalogo(self):
        for s in ('versionEsquema == 1','grupo.singleOrNull()','cat.detalle(evento.id)','capitulosLecturaMemoria'): self.assertIn(s,self.modelo)
    def test_hallazgo(self):
        self.assertIn('piezas.filter { it.hallazgo }',self.dom); self.assertIn('progreso.exploraciones',self.dom)
        self.assertNotIn('progresoLocal.explorar(',self.ui)
    def test_sellos(self):
        for s in ('cumple && !obtenido','repositorio.obtener()','repositorio.otorgar','estado?.elegible != true'): self.assertIn(s,self.dom)
    def test_sql_idempotente(self):
        sql=(ROOT/'core/database/src/main/sqldelight/com/campusdigital/core/database/ProgresoMemoria.sq').read_text()
        self.assertRegex(sql,r'insertarSello:\s*INSERT OR IGNORE')
    def test_borrado(self):
        for s in ('confirmar = true','AlertDialog','progresoLocal.borrar()','Cancelar','copias ya exportadas'): self.assertIn(s,self.ui)
    def test_acceso(self):
        for s in ('alAbrirDetalle(pieza.pieza.clave.id)','alAbrirLecturas()','Todo el contenido sigue libre','No desbloquean contenido'): self.assertIn(s,self.ui)
        self.assertIn('SeccionMemoria.PASAPORTE -> PantallaPasaporteMemoria',self.grafo)
    def test_privacidad(self):
        for s in ('rememberSaveable','SharedPreferences','DataStore','Log.','https://','http://','progresoLocal.registrar('): self.assertNotIn(s,self.ui+self.dom)
    def test_estados_y_tipos(self):
        for s in ('TipoContenidoMemoria.entries','EstadoCatalogoMemoria.Cargando','EstadoCatalogoMemoria.Error','Reintentar progreso','!ocupado','CancellationException'): self.assertIn(s,self.ui)
if __name__=='__main__': unittest.main()
