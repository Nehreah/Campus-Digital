import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*
import com.campusdigital.feature.historia.*
import kotlin.coroutines.*

private fun <T> sync(block: suspend () -> T): T {
    var salida: Result<T>? = null
    block.startCoroutine(object : Continuation<T> {
        override val context = EmptyCoroutineContext
        override fun resumeWith(result: Result<T>) { salida = result }
    })
    return checkNotNull(salida).getOrThrow()
}
private class Repo(var p: ProgresoMemoria) : RepositorioProgresoMemoria {
    override suspend fun obtener() = p
    override suspend fun explorar(contenido: ClaveContenidoMemoria, instante: Long) { error("Unexpected") }
    override suspend fun marcar(contenido: ClaveContenidoMemoria, activo: Boolean, instante: Long) { error("Unexpected") }
    override suspend fun registrar(intento: IntentoMemoria) { error("Unexpected") }
    override suspend fun otorgar(sello: SelloMemoria) { if (p.sellos.none { it.id == sello.id }) p = p.copy(sellos = p.sellos + sello) }
    override suspend fun borrar() { p = ProgresoMemoria() }
}
fun main() {
    val ok = RevisionMemoria(estado = EstadoEditorial.APROBADO)
    val id = IdMemoria("evento_fixture")
    val evento = AcontecimientoMemoria(id, FechaHistorica("2000"), TerritorioMemoria.COLOMBIA, "Evento sintético", revision = ok)
    val f = FuenteMemoria(IdMemoria("fuente_fixture"), "Fuente", listOf("Autor"), TipoFuente.ARCHIVO, "APA sintética", revision = ok)
    val a = AfirmacionMemoria(IdMemoria("hecho_fixture"), id, TipoAfirmacion.HECHO, "Hecho sintético", ok)
    val e = EvidenciaMemoria(a.id, f.id, PapelEvidencia.RESPALDA, "p. 1", revision = ok)
    val cat = CatalogoMemoria(acontecimientos = listOf(evento), fuentes = listOf(f), afirmaciones = listOf(a), evidencias = listOf(e))
    val disponibles = piezasDisponiblesArchivo(cat)
    val h = disponibles.single { it.clave.tipo == TipoContenidoMemoria.ACONTECIMIENTO }
    val l = disponibles.first { it.clave.tipo == TipoContenidoMemoria.LECTURA }
    val x = ClaveContenidoMemoria(IdMemoria("retirado"), TipoContenidoMemoria.ACONTECIMIENTO)
    val ph = ExploracionMemoria(h.clave, 1, 2)
    val pl = ExploracionMemoria(l.clave, 2, 3)
    val px = ExploracionMemoria(x, 1, 2)
    val p = ProgresoMemoria(exploraciones = listOf(ph, pl, px), marcadores = listOf(MarcadorMemoria(h.clave, 1)))
    var n = 0
    fun test(nombre: String, condicion: Boolean) { check(condicion) { nombre }; n++ }
    fun build(p: ProgresoMemoria = ProgresoMemoria(), piezas: List<PiezaArchivoVivo> = disponibles) = construirArchivoVivo(piezas, p)
    test("lecturas sin catálogo", piezasDisponiblesArchivo(null).size == 4)
    test("evento respaldado", disponibles.size == 5)
    test("evento retenido", piezasDisponiblesArchivo(cat.copy(acontecimientos = listOf(evento.copy(revision = RevisionMemoria())))).size == 4)
    test("sin hecho respaldado", piezasDisponiblesArchivo(cat.copy(evidencias = emptyList())).size == 4)
    test("fuente retenida", piezasDisponiblesArchivo(cat.copy(fuentes = listOf(f.copy(revision = RevisionMemoria())))).size == 4)
    test("esquema no admitido", piezasDisponiblesArchivo(cat.copy(versionEsquema = 2)).size == 4)
    test("id ambiguo", piezasDisponiblesArchivo(cat.copy(acontecimientos = listOf(evento, evento))).size == 4)
    test("vacío", build().piezas.isEmpty())
    test("sin sellos automáticos", build().sellos.none { it.elegible || it.obtenido })
    val fav = build(ProgresoMemoria(marcadores = p.marcadores))
    test("favorito visible", fav.piezas.single().favorita)
    test("favorito no es hallazgo", !fav.piezas.single().hallazgo && fav.sellos.none { it.elegible })
    test("retirado invisible", build(p).piezas.size == 2)
    test("hallazgo explícito", build(p).piezas.all { it.hallazgo })
    test("todos elegibles", build(p).sellos.all { it.elegible })
    test("solo evento", build(ProgresoMemoria(exploraciones = listOf(ph))).sellos.filter { it.elegible }.map { it.criterio } == listOf(CriterioSelloArchivo.ARCHIVO))
    test("solo lectura", build(ProgresoMemoria(exploraciones = listOf(pl))).sellos.filter { it.elegible }.map { it.criterio } == listOf(CriterioSelloArchivo.LECTURA))
    test("orden determinista", build(p) == build(p, disponibles.reversed()))
    test("duplicados idénticos", build(p) == build(p, disponibles + h))
    test("metadatos conflictivos", build(p, disponibles + h.copy(titulo = "Conflicto")).piezas.none { it.pieza.clave == h.clave })
    test("tipo no colisiona", build(p, disponibles + h.copy(clave = h.clave.copy(tipo = TipoContenidoMemoria.LECTURA))).piezas.size == 2)
    val repo = Repo(p)
    val sello = CriterioSelloArchivo.ARCHIVO.id
    test("rechaza sello desconocido", !sync { reclamarSelloArchivo(repo, disponibles, IdMemoria("desconocido"), 4) })
    test("reclamo explícito", sync { reclamarSelloArchivo(repo, disponibles, sello, 4) })
    test("repetición sin duplicado", !sync { reclamarSelloArchivo(repo, disponibles, sello, 8) } && repo.p.sellos.single().obtenido == 4L)
    test("conserva sello conocido sin catálogo", build(repo.p, piezasDisponiblesArchivo(null)).sellos.first().obtenido)
    test("no revela sello desconocido", build(p.copy(sellos = listOf(SelloMemoria(IdMemoria("otro"), 0)))).sellos.none { it.obtenido })
    sync { repo.borrar() }
    test("borrado total", build(repo.p) == build())
    test("revalida tras borrado", !sync { reclamarSelloArchivo(repo, disponibles, sello, 9) })
    test("instante inválido", runCatching { sync { reclamarSelloArchivo(repo, disponibles, sello, -1) } }.isFailure)
    println("$n comprobaciones Archivo Vivo aprobadas")
}
