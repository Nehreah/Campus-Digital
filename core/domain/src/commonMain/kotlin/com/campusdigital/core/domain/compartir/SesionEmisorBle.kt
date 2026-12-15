package com.campusdigital.core.domain.compartir

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.Perfil

/**
 * Máquina de estados del lado emisor para compartir la tarjeta por BLE (plan 8.3).
 *
 * Impide generar el mensaje cifrado mientras el usuario no confirme el código
 * visual de 6 dígitos y destruye el material criptográfico al enviar o cerrar.
 */
class SesionEmisorBle(
    private val criptografia: CriptografiaBle,
    private val mtu: Int = MTU_MINIMO_BLE,
) {
    var estado: EstadoDeSesionBle = EstadoDeSesionBle.Inicial
        private set

    private var parPropio: ParDeClavesX25519? = null
    private var clavePublicaReceptor: ByteArray? = null
    private var clavesDeSesion: ClavesDeSesionBle? = null
    private val reensamblador = ReensambladorBle()

    /** Genera la clave efímera X25519 y devuelve los fragmentos del saludo inicial. */
    fun iniciarSaludo(): Resultado<List<ByteArray>> {
        if (estado != EstadoDeSesionBle.Inicial) return falloSesion("estado_invalido")
        val par = criptografia.generarParEfimero()
        val fragmentos =
            FragmentadorBle.fragmentar(
                tipo = TipoDeMensajeBle.SALUDO_EMISOR,
                carga = construirCargaSaludo(par.clavePublica),
                mtu = mtu,
            )
        return when (fragmentos) {
            is Resultado.Fallo -> {
                par.limpiar()
                fragmentos
            }
            is Resultado.Exito -> {
                parPropio = par
                reensamblador.reiniciar()
                estado = EstadoDeSesionBle.EsperandoSaludo
                fragmentos
            }
        }
    }

    /**
     * Procesa fragmentos del saludo del receptor y, al completarse, devuelve el
     * código de confirmación de 6 dígitos para comparar en ambas pantallas.
     */
    fun recibirFragmentoSaludo(paquete: ByteArray): Resultado<String?> {
        if (estado != EstadoDeSesionBle.EsperandoSaludo) return falloSesion("estado_invalido")
        return when (val lectura = reensamblador.recibirFragmento(paquete)) {
            is Resultado.Fallo -> lectura
            is Resultado.Exito -> {
                val mensaje = lectura.valor
                if (mensaje == null) Resultado.Exito(null) else completarSaludo(mensaje)
            }
        }
    }

    /** Registra que el usuario verificó el código visual de 6 dígitos. */
    fun confirmarCodigo(): Resultado<Unit> {
        if (estado !is EstadoDeSesionBle.EsperandoConfirmacion) return falloSesion("estado_invalido")
        estado = EstadoDeSesionBle.Confirmada
        return Resultado.Exito(Unit)
    }

    /**
     * Serializa solo los campos autorizados de [perfil], cifra con AEAD ligado
     * al transcrito y fragmenta el mensaje para enviarlo por BLE.
     */
    fun prepararEnvioTarjeta(perfil: Perfil): Resultado<List<ByteArray>> {
        if (estado != EstadoDeSesionBle.Confirmada) return falloSesion("codigo_no_confirmado")
        val cifrado =
            when (val resultado = cifrarTarjeta(perfil)) {
                is Resultado.Fallo -> return resultado
                is Resultado.Exito -> resultado.valor
            }
        val fragmentos = FragmentadorBle.fragmentar(TipoDeMensajeBle.TARJETA_CIFRADA, cifrado, mtu)
        if (fragmentos is Resultado.Exito) {
            limpiarSecretos()
            estado = EstadoDeSesionBle.Completada()
        }
        return fragmentos
    }

    /** Limpia claves efímeras y de sesión para cancelar o cerrar el canal. */
    fun cerrar() {
        limpiarSecretos()
        estado = EstadoDeSesionBle.Cerrada
    }

    private fun completarSaludo(mensaje: MensajeReensamblado): Resultado<String?> {
        val clavePar =
            when (val extraccion = extraerClaveDeSaludo(mensaje, TipoDeMensajeBle.SALUDO_RECEPTOR)) {
                is Resultado.Fallo -> return extraccion
                is Resultado.Exito -> extraccion.valor
            }
        val par = parPropio ?: return falloSesion("sesion_sin_claves")
        return when (
            val sesion =
                criptografia.derivarSesion(
                    clavePrivadaPropia = par.clavePrivada,
                    clavePublicaPropia = par.clavePublica,
                    clavePublicaPar = clavePar,
                    esEmisor = true,
                )
        ) {
            is Resultado.Fallo -> sesion
            is Resultado.Exito -> {
                clavePublicaReceptor = clavePar
                clavesDeSesion = sesion.valor
                estado = EstadoDeSesionBle.EsperandoConfirmacion(sesion.valor.codigoConfirmacion)
                Resultado.Exito(sesion.valor.codigoConfirmacion)
            }
        }
    }

    private fun cifrarTarjeta(perfil: Perfil): Resultado<ByteArray> {
        val par = parPropio ?: return falloSesion("sesion_sin_claves")
        val clavePar = clavePublicaReceptor ?: return falloSesion("sesion_sin_claves")
        val sesion = clavesDeSesion ?: return falloSesion("sesion_sin_claves")
        val transcrito = construirTranscritoBle(par.clavePublica, clavePar)
        return criptografia.cifrar(sesion.claveAead, datosDeTarjeta(perfil).aBytes(), transcrito)
    }

    private fun limpiarSecretos() {
        parPropio?.limpiar()
        parPropio = null
        clavesDeSesion?.limpiar()
        clavesDeSesion = null
        clavePublicaReceptor = null
    }
}
