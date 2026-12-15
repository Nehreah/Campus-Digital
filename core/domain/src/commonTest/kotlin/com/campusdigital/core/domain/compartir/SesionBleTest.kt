package com.campusdigital.core.domain.compartir

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.Perfil
import com.campusdigital.core.model.PreferenciasTarjeta
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class SesionBleTest {
    private val criptografia = CriptografiaBleFalsa()

    @Test
    fun `intercambio completo entrega solo campos autorizados tras confirmar codigo`() {
        val emisor = SesionEmisorBle(criptografia, MTU_MINIMO_BLE)
        val receptor = SesionReceptorBle(criptografia, MTU_MINIMO_BLE)

        val saludoEmisor = assertIs<Resultado.Exito<List<ByteArray>>>(emisor.iniciarSaludo()).valor
        var respuestaReceptor: List<ByteArray>? = null
        saludoEmisor.forEach { paquete ->
            val r = assertIs<Resultado.Exito<List<ByteArray>?>>(receptor.recibirFragmentoSaludo(paquete))
            if (r.valor != null) respuestaReceptor = r.valor
        }
        val fragmentosRespuesta = respuestaReceptor ?: error("El receptor debía responder al saludo")

        var codigoEmisor: String? = null
        fragmentosRespuesta.forEach { paquete ->
            val r = assertIs<Resultado.Exito<String?>>(emisor.recibirFragmentoSaludo(paquete))
            if (r.valor != null) codigoEmisor = r.valor
        }

        assertEquals(receptor.codigoConfirmacion(), codigoEmisor)
        assertIs<Resultado.Exito<Unit>>(emisor.confirmarCodigo())
        assertIs<Resultado.Exito<Unit>>(receptor.confirmarCodigo())

        val perfil =
            Perfil(
                nombre = "Laura",
                apellido = "Gómez",
                carrera = "Música",
                codigo = "202499999",
                correo = "laura@correounivalle.edu.co",
                telefono = "+573009998877",
                semestre = 3,
                tarjeta = PreferenciasTarjeta(mostrarCorreo = true, mostrarTelefono = false),
            )
        val paquetesTarjeta = assertIs<Resultado.Exito<List<ByteArray>>>(emisor.prepararEnvioTarjeta(perfil)).valor

        var recibidos: DatosDeTarjeta? = null
        paquetesTarjeta.forEach { paquete ->
            val r = assertIs<Resultado.Exito<DatosDeTarjeta?>>(receptor.recibirFragmentoTarjeta(paquete))
            if (r.valor != null) recibidos = r.valor
        }

        val datos = recibidos ?: error("La tarjeta debía reensamblarse y descifrarse")
        assertEquals("Laura", datos.nombre)
        assertEquals("laura@correounivalle.edu.co", datos.correo)
        assertNull(datos.telefono)
        assertEquals(3, datos.semestre)
    }

    @Test
    fun `impide enviar o recibir tarjeta antes de confirmar el codigo visual`() {
        val emisor = SesionEmisorBle(criptografia, MTU_MINIMO_BLE)
        val receptor = SesionReceptorBle(criptografia, MTU_MINIMO_BLE)

        val saludo = (emisor.iniciarSaludo() as Resultado.Exito).valor
        val resp =
            saludo.mapNotNull { (receptor.recibirFragmentoSaludo(it) as Resultado.Exito).valor }.single()
        resp.forEach { emisor.recibirFragmentoSaludo(it) }

        val perfil = Perfil(nombre = "Ana", semestre = 1)
        assertIs<Resultado.Fallo>(emisor.prepararEnvioTarjeta(perfil))
        assertIs<Resultado.Fallo>(receptor.recibirFragmentoTarjeta(byteArrayOf(1, 3, 0, 0, 0, 1, 9)))
    }

    @Test
    fun `detecta intermediario con claves distintas y rechaza descifrado`() {
        val emisor = SesionEmisorBle(criptografia, MTU_MINIMO_BLE)
        val receptor = SesionReceptorBle(criptografia, MTU_MINIMO_BLE)
        val atacante = SesionReceptorBle(criptografia, MTU_MINIMO_BLE)

        val saludo = (emisor.iniciarSaludo() as Resultado.Exito).valor
        val respAtacante =
            saludo.mapNotNull { (atacante.recibirFragmentoSaludo(it) as Resultado.Exito).valor }.single()
        val respReceptor =
            saludo.mapNotNull { (receptor.recibirFragmentoSaludo(it) as Resultado.Exito).valor }.single()
        respAtacante.forEach { emisor.recibirFragmentoSaludo(it) }

        val codigoEmisor = (emisor.estado as EstadoDeSesionBle.EsperandoConfirmacion).codigoConfirmacion
        val codigoReceptor = receptor.codigoConfirmacion()
        assertNotEquals(codigoReceptor, codigoEmisor)
        assertNotEquals(respReceptor.first().contentToString(), respAtacante.first().contentToString())

        emisor.confirmarCodigo()
        receptor.confirmarCodigo()
        val cifrados = (emisor.prepararEnvioTarjeta(Perfil(nombre = "Luis", semestre = 2)) as Resultado.Exito).valor
        val ultimo = cifrados.map { receptor.recibirFragmentoTarjeta(it) }.last()
        assertIs<Resultado.Fallo>(ultimo)
    }

    @Test
    fun `cerrar limpia la sesion y bloquea operaciones posteriores`() {
        val emisor = SesionEmisorBle(criptografia, MTU_MINIMO_BLE)
        emisor.iniciarSaludo()
        emisor.cerrar()

        assertEquals(EstadoDeSesionBle.Cerrada, emisor.estado)
        assertIs<Resultado.Fallo>(emisor.confirmarCodigo())
        assertIs<Resultado.Fallo>(emisor.prepararEnvioTarjeta(Perfil(nombre = "Ana", semestre = 1)))
    }
}

private class CriptografiaBleFalsa : CriptografiaBle {
    private var contador = 1

    override fun generarParEfimero(): ParDeClavesX25519 {
        val semilla = contador++.toByte()
        val privada = ByteArray(TAMANO_CLAVE_X25519) { semilla }
        val publica = ByteArray(TAMANO_CLAVE_X25519) { (semilla + 40).toByte() }
        return ParDeClavesX25519(privada, publica)
    }

    override fun derivarSesion(
        clavePrivadaPropia: ByteArray,
        clavePublicaPropia: ByteArray,
        clavePublicaPar: ByteArray,
        esEmisor: Boolean,
    ): Resultado<ClavesDeSesionBle> {
        val emisor = if (esEmisor) clavePublicaPropia else clavePublicaPar
        val receptor = if (esEmisor) clavePublicaPar else clavePublicaPropia
        val transcrito = construirTranscritoBle(emisor, receptor)
        val huella = transcrito.fold(0) { acc, b -> acc * 131 + (b.toInt() and 0xFF) }
        val claveAead =
            ByteArray(32) { i ->
                val mezcla = transcrito[(i * 7) % transcrito.size].toInt() xor (huella ushr (i % 24))
                (mezcla xor (i + 17)).toByte()
            }
        val suma = claveAead.fold(0) { acc, b -> (acc * 31 + (b.toInt() and 0xFF)) and 0x7FFF_FFFF }
        val codigo = (suma % 1_000_000).toString().padStart(LONGITUD_CODIGO_CONFIRMACION, '0')
        return Resultado.Exito(ClavesDeSesionBle(claveAead, codigo))
    }

    override fun cifrar(
        claveAead: ByteArray,
        datosPlanos: ByteArray,
        datosAutenticados: ByteArray,
    ): Resultado<ByteArray> {
        val etiqueta = firmaSimple(claveAead, datosPlanos, datosAutenticados)
        val cuerpo =
            ByteArray(datosPlanos.size) { i ->
                (datosPlanos[i].toInt() xor claveAead[i % 32].toInt()).toByte()
            }
        return Resultado.Exito(etiqueta + cuerpo)
    }

    override fun descifrar(
        claveAead: ByteArray,
        datosCifrados: ByteArray,
        datosAutenticados: ByteArray,
    ): Resultado<ByteArray> {
        if (datosCifrados.size < 4) {
            return Resultado.Fallo(ErrorDeOperacion("tamano_invalido", "Fallo"))
        }
        val etiqueta = datosCifrados.copyOfRange(0, 4)
        val cuerpo = datosCifrados.copyOfRange(4, datosCifrados.size)
        val planos = ByteArray(cuerpo.size) { i -> (cuerpo[i].toInt() xor claveAead[i % 32].toInt()).toByte() }
        val esperada = firmaSimple(claveAead, planos, datosAutenticados)
        return if (etiqueta.contentEquals(esperada)) {
            Resultado.Exito(planos)
        } else {
            Resultado.Fallo(ErrorDeOperacion("autenticacion_fallida", "Fallo"))
        }
    }

    private fun firmaSimple(
        clave: ByteArray,
        planos: ByteArray,
        aad: ByteArray,
    ): ByteArray {
        val h = (clave.contentHashCode() * 31 + planos.contentHashCode()) * 31 + aad.contentHashCode()
        return byteArrayOf((h ushr 24).toByte(), (h ushr 16).toByte(), (h ushr 8).toByte(), h.toByte())
    }
}
