import com.campusdigital.feature.historia.*
import com.campusdigital.core.model.memoria.*

fun main() {
    val aprobado = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    val retenido = RevisionMemoria(estado = EstadoEditorial.RETENIDO)
    val cali = TerritorioMemoria.CALI_UNIVALLE
    val col = TerritorioMemoria.COLOMBIA
    fun id(v: String) = IdMemoria(v)
    fun evento(v: String, f: FechaHistorica, t: TerritorioMemoria = cali, r: RevisionMemoria = aprobado) =
        AcontecimientoMemoria(id(v), f, t, v, revision = r)
    val a = evento("a", FechaHistorica("1990", FechaParcial(1990)))
    val b = evento("b", FechaHistorica("1989–1992", FechaParcial(1989), FechaParcial(1992), true), col)
    val c = evento("c", FechaHistorica("Fecha desconocida"))
    val d = evento("d", FechaHistorica("1990, mayo", FechaParcial(1990, 5)))
    val e = evento("e", FechaHistorica("2000", FechaParcial(2000)), r = retenido)
    val tema = ConceptoMemoria(id("tema"), "Tema", "Definición", id("fuente"), aprobado)
    val privado = tema.copy(id = id("privado"), revision = retenido)
    val hecho = AfirmacionMemoria(id("hecho"), a.id, TipoAfirmacion.HECHO, "Texto de prueba", aprobado)
    val vinculo = VinculoConceptoMemoria(a.id, tema.id, hecho.id, "Prueba", aprobado)
    val catalogo = CatalogoMemoria(acontecimientos = listOf(c, d, a, b, e), conceptos = listOf(tema, privado), afirmaciones = listOf(hecho),
        vinculosConceptos = listOf(vinculo, vinculo.copy(conceptoId = privado.id), vinculo.copy(acontecimientoId = b.id)))
    check(catalogo.cronologia() == listOf(b, a, d, c))
    check(catalogo.cronologia(FiltrosCronologia(territorio = col)) == listOf(b))
    check(catalogo.cronologia(FiltrosCronologia(periodo = PeriodoCronologia.Decada(1980))) == listOf(b))
    check(catalogo.cronologia(FiltrosCronologia(periodo = PeriodoCronologia.Decada(1990))) == listOf(b, a, d))
    check(catalogo.cronologia(FiltrosCronologia(periodo = PeriodoCronologia.SinFecha)) == listOf(c))
    check(catalogo.cronologia(FiltrosCronologia(periodo = PeriodoCronologia.Decada(2000))).isEmpty())
    check(catalogo.periodosCronologia() == listOf(PeriodoCronologia.Todos, PeriodoCronologia.Decada(1980), PeriodoCronologia.Decada(1990), PeriodoCronologia.SinFecha))
    check(catalogo.temasCronologia() == listOf(tema))
    check(catalogo.cronologia(FiltrosCronologia(tema = tema.id)) == listOf(a))
    check(catalogo.cronologia(FiltrosCronologia(tema = privado.id)).isEmpty())
    check(catalogo.cronologia(FiltrosCronologia(cali, PeriodoCronologia.Decada(1990), tema.id)) == listOf(a))
    check(catalogo.cronologia(FiltrosCronologia(col, PeriodoCronologia.Decada(1990), tema.id)).isEmpty())
    check(catalogo.copy(vinculosConceptos = listOf(vinculo.copy(revision = retenido))).temasCronologia().isEmpty())
    check(catalogo.copy(afirmaciones = listOf(hecho.copy(revision = retenido))).temasCronologia().isEmpty())
    check(CatalogoMemoria().periodosCronologia() == listOf(PeriodoCronologia.Todos))
    check(CatalogoMemoria().cronologia().isEmpty())
    check(descripcionPrecisionCronologia(b.fecha) == "Intervalo histórico · Fecha aproximada")
    check(descripcionPrecisionCronologia(c.fecha) == "Fecha sin determinar")
    check(descripcionPrecisionCronologia(d.fecha) == "Precisión: mes")
    check(descripcionPrecisionCronologia(a.fecha) == "Precisión: año")
    check(descripcionPrecisionCronologia(FechaHistorica("15 mayo 1990", FechaParcial(1990, 5, 15))) == "Precisión: día")
    check(etiquetaPeriodoCronologia(PeriodoCronologia.Decada(0)) == "1–9")
    check(etiquetaPeriodoCronologia(PeriodoCronologia.Decada(9990)) == "9990–9999")
    check(runCatching { PeriodoCronologia.Decada(1991) }.isFailure)
    println("24 comprobaciones aisladas de cronología superadas")
}
