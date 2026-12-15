package com.campusdigital.core.security.preferencias

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.campusdigital.core.model.feed.AjustesDelFeed
import com.google.crypto.tink.Aead
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AlmacenDeAjustesFeedDataStoreTest {
    @Test
    fun `persiste ajustes cifrados, acota intervalo y recuerda IDs notificados`(
        @TempDir carpeta: File,
    ) = runTest {
        val datos =
            PreferenceDataStoreFactory.create(
                scope = TestScope(UnconfinedTestDispatcher(testScheduler)),
                produceFile = { File(carpeta, "ajustes.preferences_pb") },
            )
        val almacen = AlmacenDeAjustesFeedDataStore(datos, CifradorDePreferencias(AeadXorPrueba()))

        assertEquals(AjustesDelFeed(), almacen.obtener())

        almacen.guardar(
            AjustesDelFeed(
                notificarNoticias = false,
                notificarNotificaciones = true,
                notificarAlertas = true,
                imagenesSoloWifi = false,
                intervaloHoras = 24,
            ),
        )
        val leido = almacen.obtener()
        assertFalse(leido.notificarNoticias)
        assertFalse(leido.imagenesSoloWifi)
        assertEquals(AjustesDelFeed.INTERVALO_MAXIMO_HORAS, leido.intervaloHoras)

        almacen.marcarNotificados(listOf("e1", "e2"))
        almacen.marcarNotificados(listOf("e2", "e3"))
        val ids = almacen.idsYaNotificados()
        assertEquals(setOf("e1", "e2", "e3"), ids)
        assertTrue("e2" in ids)
    }
}

private class AeadXorPrueba : Aead {
    override fun encrypt(
        plaintext: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray = plaintext.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()

    override fun decrypt(
        ciphertext: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray = ciphertext.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
}
