package com.campusdigital.core.domain.compartir

import com.campusdigital.core.common.resultado.Resultado

/**
 * Máquina de estados del lado receptor para recibir una tarjeta por BLE (plan 8.3).
 *
 * No descifra ni acepta fragmentos de la tarjeta hasta confirmar el código
 * visual de 6 dígitos, y valida cada campo recibido antes de entregarlo.
 */
class SesionReceptorBle(
    private val criptografia: CriptografiaBle,
    private val mtu: Int = MTU_MINIMO_BLE,
) {
    var estado: EstadoDeSesionBle = EstadoDeSesionBle.Inicial
        private set

    private var parPropio: ParDeClavesX25519? = null
    private var clavePublicaEmisor: ByteArray? = null
    private var clavesDeSesion: ClavesDeSesionBle? = null
    private val reensamblador = ReensambladorBle()

    /**
     * Procesa fragmentos del saludo del emisor y, al completarse, genera la
     * sesión, prepara los fragmentos del saludo propio y fija el código visual.
     */
    fun recibirFragmentoSaludo(paquete: ByteArray): Resultado<List<ByteArray>?> {
        if (estado != EstadoDeSesionBle.Inicial) return falloSesion("estado_invalido")
        return when (val lectura = reensamblador.recibirFragmento(paquete)) {
            is Resultado.Fallo -> lectura
            is Resultado.Exito -> {
                val mensaje = lectura.valor
                if (mensaje == null) Resultado.Exito(null) else completarSaludo(mensaje)
            }
        }
    }

    /** Devuelve el código visual de 6 dígitos una vez completado el saludo. */
    fun codigoConfirmacion(): String? = (estado as? EstadoDeSesionBle.EsperandoConfirmacion)?.codigoConfirmacion

    /** Registra la confirmación visual del usuario para habilitar la recepción. */
    fun confirmarCodigo(): Resultado<Unit> {
        if (estado !is EstadoDeSesionBle.EsperandoConfirmacion) return falloSesion("estado_invalido")
        reensamblador.reiniciar()
        estado = EstadoDeSesionBle.Confirmada
        return Resultado.Exito(Unit)
    }

    /**
     * Reensambla la carga cifrada, verifica autenticación AEAD y decodifica
     * [DatosDeTarjeta] para mostrar la vista previa al usuario.
     */
    fun recibirFragmentoTarjeta(paquete: ByteArray): Resultado<DatosDeTarjeta?> {
        if (estado != EstadoDeSesionBle.Confirmada) return falloSesion("codigo_no_confirmado")
        return when (val lectura = reensamblador.recibirFragmento(paquete)) {
            is Resultado.Fallo -> lectura
            is Resultado.Exito -> {
                val mensaje = lectura.valor
                if (mensaje == null) Resultado.Exito(null) else descifrarTarjeta(mensaje)
            }
        }
    }

    /** Limpia las claves en memoria si la sesión se cancela o expira. */
    fun cerrar() {
        limpiarSecretos()
        estado = EstadoDeSesionBle.Cerrada
    }

    private fun completarSaludo(mensaje: MensajeReensamblado): Resultado<List<ByteArray>?> {
        val claveEmisor =
            when (val extraccion = extraerClaveDeSaludo(mensaje, TipoDeMensajeBle.SALUDO_EMISOR)) {
                is Resultado.Fallo -> return extraccion
                is Resultado.Exito -> extraccion.valor
            }
        val par = criptografia.generarParEfimero()
        val sesion =
            when (val derivacion = derivarConPar(par, claveEmisor)) {
                is Resultado.Fallo -> {
                    par.limpiar()
                    return derivacion
                }
                is Resultado.Exito -> derivacion.valor
            }
        return emitirRespuestaSaludo(par, claveEmisor, sesion)
    }

    private fun derivarConPar(
        par: ParDeClavesX25519,
        claveEmisor: ByteArray,
    ): Resultado<ClavesDeSesionBle> =
        criptografia.derivarSesion(
            clavePrivadaPropia = par.clavePrivada,
            clavePublicaPropia = par.clavePublica,
            clavePublicaPar = claveEmisor,
            esEmisor = false,
        )

    private fun emitirRespuestaSaludo(
        par: ParDeClavesX25519,
        claveEmisor: ByteArray,
        sesion: ClavesDeSesionBle,
    ): Resultado<List<ByteArray>?> {
        val respuesta =
            FragmentadorBle.fragmentar(
                tipo = TipoDeMensajeBle.SALUDO_RECEPTOR,
                carga = construirCargaSaludo(par.clavePublica),
                mtu = mtu,
            )
        return when (respuesta) {
            is Resultado.Fallo -> {
                par.limpiar()
                sesion.limpiar()
                respuesta
            }
            is Resultado.Exito -> {
                parPropio = par
                clavePublicaEmisor = claveEmisor
                clavesDeSesion = sesion
                reensamblador.reiniciar()
                estado = EstadoDeSesionBle.EsperandoConfirmacion(sesion.codigoConfirmacion)
                respuesta
            }
        }
    }

    private fun descifrarTarjeta(mensaje: MensajeReensamblado): Resultado<DatosDeTarjeta?> {
        if (mensaje.tipo != TipoDeMensajeBle.TARJETA_CIFRADA) return falloSesion("tipo_mensaje_inesperado")
        val datos = leerYDescifrar(mensaje.carga)
        if (datos is Resultado.Exito) {
            limpiarSecretos()
            estado = EstadoDeSesionBle.Completada(datos.valor)
        }
        return datos
    }

    private fun leerYDescifrar(carga: ByteArray): Resultado<DatosDeTarjeta> {
        val par = parPropio ?: return falloSesion("sesion_sin_claves")
        val claveEmisor = clavePublicaEmisor ?: return falloSesion("sesion_sin_claves")
        val sesion = clavesDeSesion ?: return falloSesion("sesion_sin_claves")
        val transcrito = construirTranscritoBle(claveEmisor, par.clavePublica)
        return when (val descifrado = criptografia.descifrar(sesion.claveAead, carga, transcrito)) {
            is Resultado.Fallo -> descifrado
            is Resultado.Exito -> DatosDeTarjeta.desdeBytes(descifrado.valor)
        }
    }

    private fun limpiarSecretos() {
        parPropio?.limpiar()
        parPropio = null
        clavesDeSesion?.limpiar()
        clavesDeSesion = null
        clavePublicaEmisor = null
    }
}
