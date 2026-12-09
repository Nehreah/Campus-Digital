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
 * Construye el almacén de preferencias de seguridad de la app (plan 2.4).
 *
 * La clave AEAD la genera Tink y la envuelve el Android Keystore: el archivo de
 * DataStore solo contiene textos cifrados, y la clave que los descifra no se
 * puede exportar del dispositivo. Se guarda una sola instancia porque DataStore
 * no permite abrir dos veces el mismo archivo en el mismo proceso.
 */
object PreferenciasDeSeguridadFabrica {
    @Volatile
    private var instancia: AlmacenDePreferencias? = null

    fun obtener(contexto: Context): AlmacenDePreferencias =
        instancia ?: synchronized(this) {
            instancia ?: crear(contexto.applicationContext).also { instancia = it }
        }

    private fun crear(contexto: Context): AlmacenDePreferencias {
        val cifrador = CifradorDePreferencias(crearAead(contexto))
        val datos =
            PreferenceDataStoreFactory.create(
                corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
                produceFile = { File(contexto.filesDir, NOMBRE_ARCHIVO) },
            )
        return AlmacenDePreferenciasDataStore(datos, cifrador)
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

    private const val NOMBRE_ARCHIVO = "seguridad.preferences_pb"
    private const val PREFERENCIAS_CLAVES = "campusdigital_tink"
    private const val NOMBRE_CLAVES = "claves_preferencias"
    private const val ALIAS_MAESTRA = "campusdigital_preferencias"
}
