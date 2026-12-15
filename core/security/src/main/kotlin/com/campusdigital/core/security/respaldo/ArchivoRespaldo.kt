package com.campusdigital.core.security.respaldo

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Formato v1: cabecera fija, registros AEAD numerados y registro final autenticado. */
object ArchivoRespaldo {
    const val MAX_REGISTRO = 512 * 1024
    private const val MAX_TOTAL = 160L * 1024 * 1024
    private const val MAX_REGISTROS = 300_000
    private const val ITERACIONES = 600_000
    private val magia = byteArrayOf(67, 68, 66, 65, 67, 75, 1, 0)
    private const val CABECERA = 32

    private fun clave(frase: CharArray, cabecera: ByteArray): ByteArray {
        require(frase.size in 12..256) { "Frase de paso inválida" }
        val spec = PBEKeySpec(frase, cabecera.copyOfRange(8, 24), ITERACIONES, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun cifrar(modo: Int, clave: ByteArray, cabecera: ByteArray, indice: Int, datos: ByteArray): ByteArray {
        val nonce = ByteBuffer.allocate(12).put(cabecera, 24, 8).putInt(indice).array()
        return Cipher.getInstance("AES/GCM/NoPadding").run {
            init(modo, SecretKeySpec(clave, "AES"), GCMParameterSpec(128, nonce))
            updateAAD(cabecera)
            updateAAD(ByteBuffer.allocate(4).putInt(indice).array())
            doFinal(datos)
        }
    }

    fun escribir(salida: OutputStream, frase: CharArray, contenido: (Escritor) -> Unit) {
        val cabecera = ByteArray(CABECERA).also { SecureRandom().nextBytes(it) }
        magia.copyInto(cabecera)
        val clave = clave(frase, cabecera)
        try {
            val destino = DataOutputStream(salida)
            destino.write(cabecera)
            val escritor = Escritor(destino, clave, cabecera)
            contenido(escritor)
            escritor.terminar()
            destino.flush()
        } finally {
            clave.fill(0)
        }
    }

    fun leer(entrada: InputStream, frase: CharArray, contenido: (Lector) -> Unit) {
        val origen = DataInputStream(entrada)
        val cabecera = ByteArray(CABECERA).also { origen.readFully(it) }
        require(cabecera.copyOfRange(0, 8).contentEquals(magia)) { "Formato no compatible" }
        val clave = clave(frase, cabecera)
        try {
            val lector = Lector(origen, clave, cabecera)
            contenido(lector)
            lector.comprobarFin()
        } finally {
            clave.fill(0)
        }
    }

    class Escritor internal constructor(
        private val salida: DataOutputStream,
        private val clave: ByteArray,
        private val cabecera: ByteArray,
    ) {
        private var indice = 0
        private var total = 0L
        private var finalizado = false

        fun registro(datos: ByteArray) {
            require(datos.isNotEmpty())
            trama(datos)
        }

        internal fun terminar() {
            trama(byteArrayOf())
            finalizado = true
        }

        private fun trama(datos: ByteArray) {
            require(!finalizado && indice < MAX_REGISTROS && datos.size <= MAX_REGISTRO)
            total += datos.size + 20L
            require(total <= MAX_TOTAL)
            val cifrado = cifrar(Cipher.ENCRYPT_MODE, clave, cabecera, indice++, datos)
            salida.writeInt(cifrado.size)
            salida.write(cifrado)
        }
    }

    class Lector internal constructor(
        private val entrada: DataInputStream,
        private val clave: ByteArray,
        private val cabecera: ByteArray,
    ) {
        private var indice = 0
        private var total = 0L
        private var finalizado = false

        /** null solo al recibir el terminador autenticado; jamás por EOF físico. */
        fun registro(): ByteArray? {
            check(!finalizado)
            require(indice < MAX_REGISTROS)
            val longitud = entrada.readInt()
            require(longitud in 16..(MAX_REGISTRO + 16))
            total += longitud + 4L
            require(total <= MAX_TOTAL)
            val cifrado = ByteArray(longitud).also { entrada.readFully(it) }
            val datos = cifrar(Cipher.DECRYPT_MODE, clave, cabecera, indice++, cifrado)
            if (datos.isEmpty()) {
                finalizado = true
                require(entrada.read() == -1) { "Datos posteriores al final" }
                return null
            }
            return datos
        }

        /** Debe invocarse dentro de la transacción antes de confirmar la restauración. */
        fun comprobarFin() {
            if (!finalizado) require(registro() == null) { "Registros sobrantes" }
        }
    }
}
