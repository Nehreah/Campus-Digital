package com.campusdigital.core.security.preferencias

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.aead.PredefinedAeadParameters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Pruebas JVM del almacén de preferencias con DataStore (plan 2.4).
 *
 * Usan una clave AEAD en claro solo porque no hay Android Keystore en la JVM;
 * el camino de producción lo envuelve el Keystore en [PreferenciasDeSeguridadFabrica].
 */
class AlmacenDePreferenciasDataStoreTest {
    @TempDir
    lateinit var directorio: Path

    private lateinit var alcance: CoroutineScope
    private lateinit var datos: DataStore<Preferences>
    private lateinit var almacen: AlmacenDePreferenciasDataStore

    @BeforeEach
    fun preparar() {
        alcance = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        datos =
            PreferenceDataStoreFactory.create(
                scope = alcance,
                produceFile = { directorio.resolve("seguridad.preferences_pb").toFile() },
            )
        almacen = AlmacenDePreferenciasDataStore(datos, CifradorDePreferencias(crearAead()))
    }

    @AfterEach
    fun cerrar() {
        alcance.cancel()
    }

    @Test
    fun `parte con las preferencias apagadas`() =
        runBlocking {
            assertEquals(PreferenciasDeSeguridad(), almacen.preferencias.first())
        }

    @Test
    fun `guarda y recupera los cambios`() =
        runBlocking {
            almacen.actualizar { actuales ->
                actuales.copy(bloqueoBiometrico = true, capturasBloqueadas = true)
            }

            val leidas = almacen.preferencias.first()
            assertTrue(leidas.bloqueoBiometrico)
            assertTrue(leidas.capturasBloqueadas)
        }

    @Test
    fun `actualizar conserva lo que no cambia`() =
        runBlocking {
            almacen.actualizar { actuales -> actuales.copy(bloqueoBiometrico = true) }
            almacen.actualizar { actuales -> actuales.copy(capturasBloqueadas = true) }

            val leidas = almacen.preferencias.first()
            assertTrue(leidas.bloqueoBiometrico)
            assertTrue(leidas.capturasBloqueadas)
        }

    @Test
    fun `el archivo no guarda el valor en claro`() =
        runBlocking {
            almacen.actualizar { actuales -> actuales.copy(capturasBloqueadas = true) }

            val crudo = datos.data.first()[stringPreferencesKey("capturas_bloqueadas")]
            assertNotNull(crudo)
            assertNotEquals("true", crudo)
        }

    private companion object {
        fun crearAead(): Aead {
            AeadConfig.register()
            return KeysetHandle
                .generateNew(PredefinedAeadParameters.AES256_GCM)
                .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        }
    }
}
