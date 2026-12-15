package com.campusdigital.core.security.preferencias

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import java.io.File

/**
 * Construye los almacenes cifrados de la app (plan 2.4 y 6.5).
 *
 * La clave AEAD la genera Tink y la envuelve el Android Keystore: el archivo de
 * DataStore solo contiene textos cifrados, y la clave que los descifra no se
 * puede exportar del dispositivo. Las preferencias de seguridad y los bloques
 * manuales del horario comparten archivo y clave, pero usan claves de
 * preferencia distintas. Se guarda una sola instancia porque DataStore no
 * permite abrir dos veces el mismo archivo en el mismo proceso.
 */
object PreferenciasDeSeguridadFabrica {
    @Volatile
    private var instancia: Instancias? = null

    fun obtener(contexto: Context): AlmacenDePreferencias = instancias(contexto).preferencias

    fun obtenerHorarioManual(contexto: Context): AlmacenDeHorarioManualDataStore = instancias(contexto).horarioManual

    fun obtenerAjustesFeed(contexto: Context): AlmacenDeAjustesFeedDataStore = instancias(contexto).ajustesFeed

    private fun instancias(contexto: Context): Instancias =
        instancia ?: synchronized(this) {
            instancia ?: crear(contexto.applicationContext).also { instancia = it }
        }

    private fun crear(contexto: Context): Instancias {
        val cifrador = CifradorDePreferencias(crearAead(contexto))
        val datos =
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                produceFile = { File(contexto.filesDir, NOMBRE_ARCHIVO) },
            )
        return Instancias(
            preferencias = AlmacenDePreferenciasDataStore(datos, cifrador),
            horarioManual = AlmacenDeHorarioManualDataStore(datos, cifrador),
            ajustesFeed = AlmacenDeAjustesFeedDataStore(datos, cifrador),
        )
    }

    private fun crearAead(contexto: Context): Aead {
        AeadConfig.register()
        val gestor =
            AndroidKeysetManager
                .Builder()
                .withSharedPref(contexto, NOMBRE_CLAVES, PREFERENCIAS_CLAVES)
                .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
                .withMasterKeyUri("android-keystore://$ALIAS_MAESTRA")
                .build()
        return gestor.keysetHandle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
    }

    private class Instancias(
        val preferencias: AlmacenDePreferencias,
        val horarioManual: AlmacenDeHorarioManualDataStore,
        val ajustesFeed: AlmacenDeAjustesFeedDataStore,
    )

    private const val NOMBRE_ARCHIVO = "seguridad.preferences_pb"
    private const val PREFERENCIAS_CLAVES = "campusdigital_tink"
    private const val NOMBRE_CLAVES = "claves_preferencias"
    private const val ALIAS_MAESTRA = "campusdigital_preferencias"
}
