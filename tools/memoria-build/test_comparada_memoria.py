"""Contratos de integración 17.28; la escala y las aristas se prueban en JVM."""
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[2]
F=ROOT/'feature/historia/src/main/kotlin/com/campusdigital/feature/historia'
class ComparadaMemoriaTest(unittest.TestCase):
    def setUp(self):
        self.m=(F/'ModeloComparadaMemoria.kt').read_text(); self.ui=(F/'PantallaComparadaMemoria.kt').read_text(); self.cr=(F/'PantallaCronologiaMemoria.kt').read_text()
    def test_tres_carriles(self):
        for s in ('TerritorioMemoria.entries.forEach','ventana.posicion(dia)','b.evento.fecha.aproximada','CarrilesComparados(ventana, visibles)'): self.assertIn(s,self.ui)
    def test_escala_real(self):
        for s in ('365 * a + a / 4 - a / 100 + a / 400','cotaInicial()','cotaFinal()','(dia - inicio).toFloat() / amplitud','if (fin < inicio) null'): self.assertIn(s,self.m)
    def test_incertidumbre(self):
        for s in ('Sin posición temporal determinada','descripcionPrecisionCronologia(evento.fecha)','evento.fecha.etiqueta','no expresa un margen conocido'): self.assertIn(s,self.ui)
    def test_zoom(self):
        for s in ('ventana.zoom(factor / 2, total)','ventana.zoom(factor * 2, total)','ventana.mover(-1, total)','ventana.mover(1, total)','Restablecer escala'): self.assertIn(s,self.ui)
    def test_grafo_documentado(self):
        for s in ('detalle(it.id)','rutasTematicas()','r.relacion.fundamento','paso.vinculo.explicacion','r.fuentes.distinctBy','TipoNodoConstelacion.CONCEPTO'): self.assertIn(s,self.m)
        for s in ('arista.fundamento','it.referenciaApa','no indica causalidad'): self.assertIn(s,self.ui)
    def test_navegacion(self):
        for s in ('rememberSaveableStateHolder','SaveableStateProvider','ContenidoListaCronologiaMemoria','ContenidoComparadaMemoria','ContenidoConstelacionMemoria'): self.assertIn(s,self.cr)
        self.assertIn('abrir(evento.id)',self.ui); self.assertIn('alAbrirAtlas(vecino.id)',self.ui)
    def test_lista_alternativa(self):
        for s in ('items(visibles','Índice de nodos','Buscar nodo','Explorar conexiones de este nodo','clearAndSetSemantics','contentDescription','minHeight = 48.dp'): self.assertIn(s,self.ui)
    def test_privacidad(self):
        for s in ('http://','https://','SharedPreferences','progresoLocal','Log.','DataStore','NavHost('): self.assertNotIn(s,self.ui+self.m)
if __name__=='__main__': unittest.main()
