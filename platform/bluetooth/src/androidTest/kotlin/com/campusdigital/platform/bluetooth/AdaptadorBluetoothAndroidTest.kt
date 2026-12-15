package com.campusdigital.platform.bluetooth

import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.domain.compartir.ClavesDeSesionBle
import com.campusdigital.core.domain.compartir.CriptografiaBle
import com.campusdigital.core.domain.compartir.ParDeClavesX25519
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AdaptadorBluetoothAndroidTest {
    @Test
    fun consultaPermisosYDisponibilidadSinExcepciones() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        val adaptador = AdaptadorBluetoothAndroid(contexto, CriptografiaDePrueba())

        assertEquals(PermisosBluetooth.paraEmitir(Build.VERSION.SDK_INT), adaptador.permisosRequeridos(true))
        assertEquals(PermisosBluetooth.paraRecibir(Build.VERSION.SDK_INT), adaptador.permisosRequeridos(false))
        assertNotNull(adaptador.disponibilidadPara(true))
        assertNotNull(adaptador.disponibilidadPara(false))
    }
}

private class CriptografiaDePrueba : CriptografiaBle {
    override fun generarParEfimero() = ParDeClavesX25519(ByteArray(32), ByteArray(32))

    override fun derivarSesion(
        clavePrivadaPropia: ByteArray,
        clavePublicaPropia: ByteArray,
        clavePublicaPar: ByteArray,
        esEmisor: Boolean,
    ): Resultado<ClavesDeSesionBle> = Resultado.Exito(ClavesDeSesionBle(ByteArray(32), "000000"))

    override fun cifrar(
        claveAead: ByteArray,
        datosPlanos: ByteArray,
        datosAutenticados: ByteArray,
    ): Resultado<ByteArray> = Resultado.Exito(datosPlanos)

    override fun descifrar(
        claveAead: ByteArray,
        datosCifrados: ByteArray,
        datosAutenticados: ByteArray,
    ): Resultado<ByteArray> = Resultado.Exito(datosCifrados)
}
