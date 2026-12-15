"""Contratos estáticos de navegación 17.17; no sustituyen pruebas Android."""
import re
import unittest
from pathlib import Path
import auditar_base as base

ROOT = Path(__file__).resolve().parents[2]
APP = ROOT / 'app/src/main/kotlin/com/campusdigital/navegacion'
FEATURE = ROOT / 'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'

class NavegacionMemoriaTest(unittest.TestCase):
    def setUp(self):
        self.destino = (APP/'Destino.kt').read_text()
        self.principal = (APP/'NavegacionPrincipal.kt').read_text()
        self.grafo = (APP/'GrafoMemoria.kt').read_text()
        self.secciones = (FEATURE/'SeccionMemoria.kt').read_text()
        self.pantalla = (FEATURE/'PantallaHistoria.kt').read_text()
        self.indice = (FEATURE/'PantallaNavegacionMemoria.kt').read_text() + (FEATURE/'PantallaInicioMemoria.kt').read_text()

    def test_cinco_destinos_con_identidad_estable(self):
        rutas = re.findall(r'^\s*[A-Z]+\("([^"]+)",\s*"([^"]+)"', self.destino, re.M)
        self.assertEqual([r for r,t in rutas], ['perfil','carrera','campus','asuntos','historia'])
        self.assertEqual(rutas[-1], ('historia','Memoria'))

    def test_rutas_fijas_sin_parametros(self):
        rutas = re.findall(r'"(historia/[^"\n]+)"', self.secciones)
        self.assertEqual(len(rutas),9)
        self.assertEqual(len(set(rutas)),9)
        self.assertTrue(all(re.fullmatch(r'historia/[a-z]+',r) for r in rutas))
        self.assertIn('entries.firstOrNull { it.ruta == ruta }',self.secciones)

    def test_grafo_anidado_sin_shell_duplicado(self):
        self.assertIn('navigation(startDestination = SeccionMemoria.INICIO.ruta, route = Destino.HISTORIA.ruta)',self.grafo)
        self.assertIn('grafoMemoria(controlador, componente.progresoMemoria)',self.principal)
        self.assertEqual(self.principal.count('NavHost('),1)
        self.assertNotIn('NavHost(',self.grafo+self.indice)
        self.assertNotIn('NavigationBar(',self.grafo+self.indice)

    def test_seleccion_y_restauracion_por_jerarquia(self):
        self.assertIn('destination?.hierarchy',self.principal)
        self.assertIn('selected = destino.ruta in rutasActuales',self.principal)
        for contrato in ('saveState = true','restoreState = true','launchSingleTop = true'):
            self.assertIn(contrato,self.principal)
        self.assertIn('destino != Destino.HISTORIA || destino.ruta !in rutasActuales',self.principal)

    def test_regreso_y_apertura_controlados(self):
        self.assertIn('controlador.currentDestination?.route == SeccionMemoria.INICIO.ruta',self.grafo)
        self.assertIn('seccion in SeccionMemoria.accesos',self.grafo)
        self.assertIn('popBackStack(SeccionMemoria.INICIO.ruta, inclusive = false)',self.grafo)
        self.assertIn('VolverMemoria(alVolver)',self.pantalla)
        self.assertIn('VolverMemoria(alVolver)',self.indice)

    def test_catalogo_y_progreso_conservados(self):
        self.assertIn('SeccionMemoria.ATLAS -> {',self.grafo)
        self.assertIn('PantallaHistoria(progresoLocal = progreso, alVolver = volver, seleccionInicial = seleccion, alAbrirDetalle = abrirDetalle)',self.grafo)
        self.assertIn('SeccionMemoria.PASAPORTE -> PantallaPasaporteMemoria',self.grafo)
        self.assertIn('alAbrirLecturas',self.grafo)
        for contrato in ('rememberSaveable','repositorio.cargar()','progresoLocal.marcar','progresoLocal.explorar','progresoLocal.borrar()','AlertDialog'):
            self.assertIn(contrato,self.pantalla)
        self.assertIn('En preparación',self.indice)

    def test_no_enlaces_externos_nuevos(self):
        manifest = (ROOT/'app/src/main/AndroidManifest.xml').read_text()
        self.assertNotIn('android.intent.category.BROWSABLE',manifest)
        self.assertNotIn('deepLinks',self.grafo)
        self.assertNotIn('navDeepLink',self.grafo)
        self.assertNotIn('http',self.secciones)

    def test_auditoria_admite_grafo_actual(self):
        self.assertEqual(base.auditar(ROOT)['errores_estaticos'],[])

if __name__ == '__main__': unittest.main()
