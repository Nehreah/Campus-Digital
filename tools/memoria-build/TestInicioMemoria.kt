import com.campusdigital.feature.historia.*
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.*

fun main() {
    fun evento(id: String, t: TerritorioMemoria, estado: EstadoEditorial = EstadoEditorial.APROBADO) =
        AcontecimientoMemoria(IdMemoria(id), FechaHistorica("1900", FechaParcial(1900)), t, id, revision = RevisionMemoria(estado = estado))
    val cali = evento("cali", TerritorioMemoria.CALI_UNIVALLE)
    val col = evento("colombia", TerritorioMemoria.COLOMBIA)
    val retenido = evento("retenido", TerritorioMemoria.CALI_UNIVALLE, EstadoEditorial.RETENIDO)
    val eventos = listOf(cali, col, retenido)
    fun exp(id: String, instante: Long, tipo: TipoContenidoMemoria = TipoContenidoMemoria.ACONTECIMIENTO) =
        ExploracionMemoria(ClaveContenidoMemoria(IdMemoria(id), tipo), 0, instante)
    check(conteosTerritoriosMemoria(emptyList()).values.all { it == 0 })
    check(conteosTerritoriosMemoria(eventos) == mapOf(TerritorioMemoria.CALI_UNIVALLE to 1, TerritorioMemoria.COLOMBIA to 1, TerritorioMemoria.AMERICA_LATINA to 0))
    check(ultimoAcontecimientoMemoria(eventos, null) == null)
    check(ultimoAcontecimientoMemoria(eventos, ProgresoMemoria()) == null)
    val progreso = ProgresoMemoria(exploraciones = listOf(exp("cali", 5), exp("colombia", 10), exp("retenido", 50), exp("ausente", 60), exp("cali", 70, TipoContenidoMemoria.LECTURA)))
    check(ultimoAcontecimientoMemoria(eventos, progreso) == col)
    check(ultimoAcontecimientoMemoria(listOf(cali), progreso) == cali)
    check(ultimoAcontecimientoMemoria(emptyList(), progreso) == null)
    check(ultimoAcontecimientoMemoria(eventos, ProgresoMemoria(exploraciones = listOf(exp("colombia", 10), exp("cali", 10)))) == cali)
    check(runCatching { SeleccionAtlas(consulta = "a".repeat(257)) }.isFailure)
    check(TerritorioMemoria.entries.map(::nombreTerritorioMemoria).distinct().size == 3)
    println("10 comprobaciones de portada superadas")
}
