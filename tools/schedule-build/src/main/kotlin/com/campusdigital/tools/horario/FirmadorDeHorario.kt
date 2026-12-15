package com.campusdigital.tools.horario

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.academico.horario.LectorDePaqueteHorario
import com.campusdigital.tools.feedctl.ClavesEd25519Jvm
import java.nio.file.Path
import java.security.MessageDigest
import java.util.HexFormat
import kotlin.io.path.isRegularFile
import kotlin.io.path.readBytes
import kotlin.io.path.writeText

/**
 * Valida y firma el paquete de horario generado (`manifiesto.json` y `bloques.json`)
 * con Ed25519 (plan 9.7).
 */
internal object FirmadorDeHorario {
    private const val ARCHIVO_MANIFIESTO = "manifiesto.json"
    private const val ARCHIVO_TABLA = "bloques.json"
    private const val ARCHIVO_FIRMA = "manifiesto.json.sig"

    fun firmarCarpeta(
        carpetaPaquete: Path,
        clavePrivadaTexto: String,
    ) {
        val archivoManifiesto = carpetaPaquete.resolve(ARCHIVO_MANIFIESTO)
        val archivoTabla = carpetaPaquete.resolve(ARCHIVO_TABLA)
        require(archivoManifiesto.isRegularFile() && archivoTabla.isRegularFile()) {
            "La carpeta debe contener $ARCHIVO_MANIFIESTO y $ARCHIVO_TABLA."
        }
        val bytesManifiesto = archivoManifiesto.readBytes()
        val bytesTabla = archivoTabla.readBytes()
        val paquete =
            exigirExito(
                LectorDePaqueteHorario.leer(
                    bytesManifiesto.decodeToString(),
                    bytesTabla.decodeToString(),
                ),
            )
        val shaCalculado = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytesTabla))
        require(paquete.sha256 == shaCalculado) {
            "El SHA-256 de $ARCHIVO_TABLA no coincide con $ARCHIVO_MANIFIESTO."
        }
        val privada = exigirExito(ClavesEd25519Jvm.decodificarClave(clavePrivadaTexto))
        val firma = exigirExito(ClavesEd25519Jvm.firmar(bytesManifiesto, privada))
        val firmaBase64 = ClavesEd25519Jvm.codificarFirmaBase64(firma)
        carpetaPaquete.resolve(ARCHIVO_FIRMA).writeText("$firmaBase64\n")
    }

    private fun <T> exigirExito(resultado: Resultado<T>): T =
        when (resultado) {
            is Resultado.Exito -> resultado.valor
            is Resultado.Fallo -> throw IllegalArgumentException(resultado.error.mensaje)
        }
}
