package com.campusdigital.tools.feedctl

import com.campusdigital.core.common.resultado.Resultado
import java.nio.file.Path
import kotlin.system.exitProcess

/**
 * Punto de entrada CLI de `feedctl` (plan 9.2).
 */
fun main(argumentos: Array<String>) {
    if (argumentos.isEmpty()) {
        imprimirUso()
        exitProcess(2)
    }
    val codigoSalida = ejecutarCli(argumentos)
    if (codigoSalida != 0) exitProcess(codigoSalida)
}

internal fun ejecutarCli(argumentos: Array<String>): Int =
    when (argumentos[0]) {
        "objetos" -> ejecutarObjetos(argumentos)
        "claves" -> ejecutarClaves(argumentos)
        "validar" -> ejecutarValidar(argumentos)
        "subir-version" -> ejecutarSubirVersion(argumentos)
        "firmar" -> ejecutarFirmar(argumentos)
        "verificar" -> ejecutarVerificar(argumentos)
        "optimizar-imagen" -> ejecutarOptimizarImagen(argumentos)
        "rotar-clave" -> ejecutarRotarClave(argumentos)
        "revisar-secretos" -> ejecutarRevisarSecretos(argumentos)
        else -> {
            imprimirUso()
            2
        }
    }

private fun ejecutarClaves(args: Array<String>): Int {
    if (args.size != 3) {
        System.err.println("Uso: feedctl claves <privada.key> <publica.pub>")
        return 2
    }
    return manejarResultado(ComandosFeedctl.generarClaves(Path.of(args[1]), Path.of(args[2]))) { par ->
        println("Claves generadas. Clave pública: ${par.publicaHex}")
        println("Guarda la clave privada fuera del repositorio.")
    }
}

private fun ejecutarValidar(args: Array<String>): Int {
    if (args.size < 2) {
        System.err.println("Uso: feedctl validar <feed.json> [--version-anterior N]")
        return 2
    }
    val anterior = opcion(args, "--version-anterior")?.toLongOrNull()
    return manejarResultado(ComandosFeedctl.validar(Path.of(args[1]), anterior)) { feed ->
        println("Feed válido: versión ${feed.version}, ${feed.entradas.size} entrada(s), kid=${feed.kid}.")
    }
}

private fun ejecutarSubirVersion(args: Array<String>): Int {
    if (args.size != 2) {
        System.err.println("Uso: feedctl subir-version <feed.json>")
        return 2
    }
    return manejarResultado(ComandosFeedctl.incrementarVersion(Path.of(args[1]))) { version ->
        println("Versión incrementada a $version.")
    }
}

private fun ejecutarFirmar(args: Array<String>): Int {
    if (args.size < 3) {
        System.err.println(
            "Uso: feedctl firmar <feed.json> <privada.key> [--publica <pub>] " +
                "[--salida <sig>] [--version-anterior N]",
        )
        return 2
    }
    val json = Path.of(args[1])
    val salida = opcion(args, "--salida")?.let(Path::of) ?: Path.of("$json.sig")
    val publica = opcion(args, "--publica")?.let(Path::of)
    val anterior = opcion(args, "--version-anterior")?.toLongOrNull()
    val res = ComandosFeedctl.firmar(json, Path.of(args[2]), salida, publica, anterior)
    return manejarResultado(res) {
        println("Firma escrita en $salida")
    }
}

private fun ejecutarVerificar(args: Array<String>): Int {
    if (args.size != 4) {
        System.err.println("Uso: feedctl verificar <feed.json> <feed.json.sig> <publica.pub>")
        return 2
    }
    val res = ComandosFeedctl.verificar(Path.of(args[1]), Path.of(args[2]), Path.of(args[3]))
    return manejarResultado(res) { feed ->
        println("Firma válida. Versión ${feed.version}, ${feed.entradas.size} entrada(s).")
    }
}

private fun opcion(
    args: Array<String>,
    bandera: String,
): String? {
    val indice = args.indexOf(bandera)
    return if (indice >= 0 && indice + 1 < args.size) args[indice + 1] else null
}

private inline fun <T> manejarResultado(
    resultado: Resultado<T>,
    alExito: (T) -> Unit,
): Int =
    when (resultado) {
        is Resultado.Exito -> {
            alExito(resultado.valor)
            0
        }
        is Resultado.Fallo -> {
            System.err.println("[${resultado.error.codigo}] ${resultado.error.mensaje}")
            1
        }
    }

private fun ejecutarOptimizarImagen(args: Array<String>): Int {
    if (args.size != 3) {
        System.err.println("Uso: feedctl optimizar-imagen <imagen> <carpeta-img>")
        return 2
    }
    return manejarResultado(ImagenesFeedctl.optimizar(Path.of(args[1]), Path.of(args[2]))) { img ->
        println(
            "{\"archivo\":\"${img.archivoRelativo}\",\"sha256\":\"${img.sha256}\"," +
                "\"bytes\":${img.bytes},\"ancho\":${img.ancho},\"alto\":${img.alto}}",
        )
    }
}

private fun ejecutarRotarClave(args: Array<String>): Int {
    if (args.size < 4) {
        System.err.println("Uso: feedctl rotar-clave <kid> <privada.key> <publica.pub> [--feed <feed.json>]")
        return 2
    }
    val feed = opcion(args, "--feed")?.let(Path::of)
    val res = RotacionDeClaves.rotar(args[1], Path.of(args[2]), Path.of(args[3]), feed)
    return manejarResultado(res) { rot ->
        println("Clave rotada a kid=${rot.kid}. Nueva clave pública: ${rot.par.publicaHex}")
    }
}

private fun ejecutarRevisarSecretos(args: Array<String>): Int {
    val rutas = args.drop(1).map(Path::of)
    return manejarResultado(DetectorDeSecretos.inspeccionarRutas(rutas)) {
        println("Sin secretos detectados en ${rutas.size} ruta(s).")
    }
}

private fun imprimirUso() {
    println(
        "Comandos: claves | validar | subir-version | firmar | verificar | " +
            "optimizar-imagen | rotar-clave | revisar-secretos | objetos",
    )
}
