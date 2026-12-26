package com.campusdigital.feature.campus.melendez

import com.campusdigital.core.model.academico.*
import com.campusdigital.core.model.campus.*
import java.io.File
import java.time.LocalDateTime
import java.nio.file.Files

/** Pruebas JVM sobre el mismo adaptador Kotlin que usa la app. Ejecutar desde la raíz. */
fun main() {
    val docs = File("docs/campus/psicoruta")
    val campus = Campus(File("feature/campus/src/main/assets/psicoruta/melendez.tsv").reader())
    val filas = File(docs, "rutas_referencia.csv").readLines().drop(1)
    check(filas.size == 350)
    for (line in filas) {
        val f = line.split(',')
        val origen = campus.puertas[f[0].toInt()]
        val dest = campus.edificios.getValue(f[1])
        val ruta = checkNotNull(campus.ruta(origen.nodo, dest.nodo))
        val corta = checkNotNull(campus.ruta(origen.nodo, dest.nodo, false))
        check(ruta.costeMm == f[8].toLong() && corta.costeMm == f[9].toLong()) { line }
        check(corta.metros <= ruta.metros + 1)
        check(Campus.nodosEnRevision.none { campus.puntos[it] in corta.puntos })
        check(ruta.puntos.first() == campus.puntos[origen.nodo])
        check(ruta.puntos.last() == campus.puntos[dest.nodo])
        check(Campus.nodosEnRevision.none { campus.puntos[it] in ruta.puntos })
        check(kotlin.math.abs(ruta.metros - f[2].toInt()) <= 1) { line }
        check(ruta.servicio == (f[3] == "1")) { line }
        check((dest.id in Campus.finalesLejanos) == (f[5] == "1"))
        check(campus.aviso(dest, ruta).contains("Comparte") == (f[6] == "1"))
        check((dest.id in Campus.enRevision) == (f[7] == "1"))
    }
    val ajuste = checkNotNull(campus.ajustar(campus.puntos[370]))
    val gps = checkNotNull(campus.desdeSendero(ajuste, 179, true))
    check(gps.puntos.first().distancia(campus.puntos[370]) < .01)
    check(gps.puntos.last() == campus.puntos[179])
    check(campus.ajustar(Punto.gps(3.45,-76.53)) == null)
    check(campus.accesos(370).size == 5)
    check(campus.ruta(2187, 2188) == null)
    check(campus.ruta(179, 370) { true } == null)
    check(campus.ruta(-1, 0) == null)
    check(campus.buscar("E26-2003").first().id == "E26")
    check(campus.buscar("psicologia").first().id == "D8")
    val torre = EdificioCampus("E22", ZonaCampus.E, "", 22, "331", "Torre", "Torre", null,
        EstadoEdificio.EXISTENTE, EstadoEdificio.EXISTENTE, emptyList(), emptyList(), "", emptyList())
    val catalogo = listOf(torre, torre.copy(codigo="E23", nomenclaturaPrevia="331-A"))
    check(identificar("331", catalogo) == "E22")
    check(identificar("331-A", catalogo) == "E23")
    check(identificar("E 22-300", catalogo) == "E22")
    check(identificar("331", catalogo + torre.copy(codigo="E24")) == null)
    val periodo = PeriodoAcademico(2026, MesAcademico.AGOSTO, 2026, MesAcademico.DICIEMBRE)
    val bloque = BloqueHorario(periodo, "001", "1", "Prueba", DiaDeHorario.LUNES, 10, 12, "331", "204", TipoDeBloqueHorario.AULA)
    fun a(h: Int) = agenda(listOf(bloque), catalogo, LocalDateTime.of(2026, 12, 21, h, 0)).single()
    check(a(9).detalle().contains("10:00–12:00") && a(9).detalle().contains("Aula 204"))
    check(a(9).edificio == "E22" && a(9).grupo == "1")
    check(!a(9).enCurso && a(10).enCurso && a(12).inicio.dayOfMonth == 28)
    check(agenda(listOf(bloque), catalogo, LocalDateTime.of(2027, 1, 1, 10, 0)).isEmpty())
    val control = Seguimiento(campus)
    val interior = campus.puntos[370]
    check(!control.registrar(interior, 30f, 100, 100))
    check(!control.registrar(interior, 5f, 100, 20000))
    check(control.registrar(interior, 6f, 20100, 20100))
    check(!control.registrar(interior, 6f, 20100, 20101))
    check(control.pausaExterior() == 0L)
    check(!control.llegada(interior, 15f, 20100))
    check(!control.llegada(interior, 10f, 20100))
    check(!control.llegada(interior, 10f, 23000))
    check(control.llegada(interior, 10f, 24100))
    val puertaOeste = campus.puntos[campus.puertas.minBy { campus.puntos[it.nodo].x }.nodo]
    val exteriorCerca = Punto(puertaOeste.x - 50.0, puertaOeste.y)
    val ctrlExt = Seguimiento(campus)
    check(ctrlExt.registrar(exteriorCerca, 8f, 30000, 30000))
    check(ctrlExt.pausaExterior() == 15000L)
    val exteriorMedio = Punto(puertaOeste.x - 250.0, puertaOeste.y)
    check(ctrlExt.registrar(exteriorMedio, 8f, 35000, 35000))
    check(ctrlExt.pausaExterior() == 45000L)
    val exteriorLejos = Punto(puertaOeste.x - 700.0, puertaOeste.y)
    check(ctrlExt.registrar(exteriorLejos, 8f, 40000, 40000))
    check(ctrlExt.pausaExterior() == 120000L)
    val dir = Files.createTempDirectory("melendez").toFile()
    try {
            val jsonValido = """{"nombre":"${Paquete.NOMBRE}","revision":1,"tamano":${Paquete.TAMANO},"sha256":"${Paquete.SHA}"}"""
            val m = checkNotNull(Paquete.parsearManifiesto(jsonValido))
            check(Paquete.validarManifiesto(m, soloLocal = false))
            check(!Paquete.validarManifiesto(m, soloLocal = true))
            check(!Paquete.validarManifiesto(m.copy(sha256 = "00"), soloLocal = false))
            check(Paquete.parsearManifiesto("""{"nombre":"x"}""") == null)
        val detalle = File(docs, Paquete.NOMBRE)
        val instalado = File(dir, Paquete.NOMBRE)
        detalle.inputStream().use { Paquete.instalar(instalado, it, {}, {}) }
        check(Paquete.valido(instalado))
        check(runCatching { Paquete.instalar(instalado, byteArrayOf(1,2).inputStream(), {}, {}) }.isFailure)
        check(Paquete.valido(instalado))
        check(dir.listFiles()?.size == 1)
    } finally {
        dir.deleteRecursively()
    }
    println("OK · A* frente a 350 referencias, búsqueda, horario, posición y paquete")
}
