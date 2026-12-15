import com.campusdigital.feature.historia.SeccionMemoria
fun main() {
    check(SeccionMemoria.entries.size == 9)
    check(SeccionMemoria.accesos.size == 8 && SeccionMemoria.INICIO !in SeccionMemoria.accesos)
    check(SeccionMemoria.entries.map { it.ruta }.toSet().size == 9)
    check(SeccionMemoria.entries.all { SeccionMemoria.desdeRuta(it.ruta) == it })
    check(listOf(null, "historia", "historia/atlas?x=1", "https://historia/atlas", "historia/../perfil", "HISTORIA/ATLAS").all { SeccionMemoria.desdeRuta(it) == null })
    check(SeccionMemoria.accesos.filter { it.disponible } == listOf(SeccionMemoria.ATLAS, SeccionMemoria.CRONOLOGIAS, SeccionMemoria.BIBLIOTECA, SeccionMemoria.LECTURAS, SeccionMemoria.RUTAS, SeccionMemoria.RETOS, SeccionMemoria.ARCHIVO, SeccionMemoria.PASAPORTE))
    println("6 comprobaciones de rutas aprobadas")
}
