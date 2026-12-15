package com.campusdigital.core.domain.compartir

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado

/** Tipos de mensaje intercambiados sobre GATT en una sesión BLE. */
enum class TipoDeMensajeBle(
    val codigo: Byte,
) {
    SALUDO_EMISOR(1),
    SALUDO_RECEPTOR(2),
    TARJETA_CIFRADA(3),
    ;

    companion object {
        fun desdeCodigo(codigo: Byte): TipoDeMensajeBle? = entries.firstOrNull { it.codigo == codigo }
    }
}

/** Carga completa reensamblada desde uno o más paquetes BLE. */
class MensajeReensamblado(
    val tipo: TipoDeMensajeBle,
    val carga: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MensajeReensamblado) return false
        return tipo == other.tipo && carga.contentEquals(other.carga)
    }

    override fun hashCode(): Int = 31 * tipo.hashCode() + carga.contentHashCode()
}

/**
 * Divide mensajes del protocolo BLE según el MTU negociado (plan 8.3 y 8.9).
 *
 * Cada fragmento empieza con `[version(1)][tipo(1)][indice(2)][total(2)]`, lo
 * que deja al menos 14 bytes útiles incluso con el MTU mínimo de 23 bytes.
 */
object FragmentadorBle {
    const val TAMANO_CABECERA = 6

    /** Bytes útiles máximos de un paquete BLE (excluyendo la cabecera propia). */
    fun cargaMaximaPorFragmento(mtu: Int): Resultado<Int> {
        if (mtu < MTU_MINIMO_BLE) return falloFragmento("mtu_invalido")
        val attUtil = minOf(mtu, MTU_MAXIMO_UTILES_BLE) - CABECERA_ATT_BLE
        val disponible = attUtil - TAMANO_CABECERA
        return if (disponible <= 0) {
            falloFragmento("mtu_invalido")
        } else {
            Resultado.Exito(disponible)
        }
    }

    /** Fragmenta [carga] en paquetes ordenados con versión de protocolo y total. */
    fun fragmentar(
        tipo: TipoDeMensajeBle,
        carga: ByteArray,
        mtu: Int,
    ): Resultado<List<ByteArray>> {
        if (carga.isEmpty()) return falloFragmento("carga_vacia")
        if (carga.size > TAMANO_MAXIMO_CARGA_BLE) return falloFragmento("carga_demasiado_grande")
        val porFragmento =
            when (val calculo = cargaMaximaPorFragmento(mtu)) {
                is Resultado.Fallo -> return calculo
                is Resultado.Exito -> calculo.valor
            }
        val total = (carga.size + porFragmento - 1) / porFragmento
        if (total > MAXIMO_FRAGMENTOS) return falloFragmento("demasiados_fragmentos")

        val salida =
            List(total) { indice ->
                val inicio = indice * porFragmento
                val fin = minOf(inicio + porFragmento, carga.size)
                val tamanoCuerpo = fin - inicio
                ByteArray(TAMANO_CABECERA + tamanoCuerpo).also { paquete ->
                    paquete[0] = PROTOCOLO_BLE_VERSION
                    paquete[1] = tipo.codigo
                    paquete[2] = (indice ushr 8).toByte()
                    paquete[3] = indice.toByte()
                    paquete[4] = (total ushr 8).toByte()
                    paquete[5] = total.toByte()
                    carga.copyInto(paquete, TAMANO_CABECERA, inicio, fin)
                }
            }
        return Resultado.Exito(salida)
    }
}

/**
 * Reensambla fragmentos entrantes validando versión, índices y tamaño máximo.
 */
class ReensambladorBle {
    private var tipoEsperado: TipoDeMensajeBle? = null
    private var totalEsperado: Int = 0
    private var acumuladoBytes: Int = 0
    private var completado: Boolean = false
    private val partes = linkedMapOf<Int, ByteArray>()

    /** Reinicia el estado para recibir el siguiente mensaje de la sesión. */
    fun reiniciar() {
        tipoEsperado = null
        totalEsperado = 0
        acumuladoBytes = 0
        completado = false
        partes.clear()
    }

    /**
     * Procesa un fragmento recibido. Devuelve `null` mientras falten partes y
     * el [MensajeReensamblado] completo al llegar el último fragmento esperado.
     */
    fun recibirFragmento(paquete: ByteArray): Resultado<MensajeReensamblado?> {
        val errorCabecera = validarPaquete(paquete)
        if (errorCabecera != null) return Resultado.Fallo(errorCabecera)

        val tipo = TipoDeMensajeBle.desdeCodigo(paquete[1])!!
        val indice = leerEntero16(paquete, 2)
        val total = leerEntero16(paquete, 4)
        val cuerpo = paquete.copyOfRange(FragmentadorBle.TAMANO_CABECERA, paquete.size)

        val errorEstado = validarEstado(tipo, indice, total, cuerpo.size)
        if (errorEstado != null) return Resultado.Fallo(errorEstado)

        if (tipoEsperado == null) {
            tipoEsperado = tipo
            totalEsperado = total
        }
        partes[indice] = cuerpo
        acumuladoBytes += cuerpo.size

        if (partes.size < totalEsperado) return Resultado.Exito(null)

        completado = true
        val completo = unirPartes()
        return Resultado.Exito(MensajeReensamblado(tipo = tipoEsperado!!, carga = completo))
    }

    private fun validarPaquete(paquete: ByteArray): ErrorDeOperacion? =
        when {
            completado -> errorFragmento("mensaje_ya_completado")
            paquete.size <= FragmentadorBle.TAMANO_CABECERA -> errorFragmento("fragmento_incompleto")
            paquete[0] != PROTOCOLO_BLE_VERSION -> errorFragmento("version_ble_no_soportada")
            TipoDeMensajeBle.desdeCodigo(paquete[1]) == null -> errorFragmento("tipo_mensaje_invalido")
            else -> null
        }

    private fun validarEstado(
        tipo: TipoDeMensajeBle,
        indice: Int,
        total: Int,
        tamanoCuerpo: Int,
    ): ErrorDeOperacion? =
        when {
            total <= 0 -> errorFragmento("total_fragmentos_invalido")
            indice !in 0 until total -> errorFragmento("indice_fragmento_invalido")
            tipoEsperado != null && (tipo != tipoEsperado || total != totalEsperado) ->
                errorFragmento("fragmento_inconsistente")
            indice in partes -> errorFragmento("fragmento_duplicado")
            acumuladoBytes + tamanoCuerpo > TAMANO_MAXIMO_CARGA_BLE ->
                errorFragmento("carga_demasiado_grande")
            else -> null
        }

    private fun unirPartes(): ByteArray {
        val salida = ByteArray(acumuladoBytes)
        var cursor = 0
        for (indice in 0 until totalEsperado) {
            val trozo = partes.getValue(indice)
            trozo.copyInto(salida, cursor)
            cursor += trozo.size
        }
        return salida
    }

    private fun leerEntero16(
        paquete: ByteArray,
        inicio: Int,
    ): Int = ((paquete[inicio].toInt() and 0xFF) shl 8) or (paquete[inicio + 1].toInt() and 0xFF)
}

private const val MAXIMO_FRAGMENTOS = 65_535

private fun errorFragmento(codigo: String): ErrorDeOperacion =
    ErrorDeOperacion(
        codigo = codigo,
        mensaje = "El mensaje Bluetooth recibido no es válido.",
    )

private fun falloFragmento(codigo: String): Resultado.Fallo = Resultado.Fallo(errorFragmento(codigo))
