package com.campusdigital.platform.contacts

import android.content.ContentResolver
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/** Contacto elegido en el selector del sistema (plan 6.11). */
data class ContactoElegido(
    val nombre: String,
    val telefono: String? = null,
    val correo: String? = null,
)

/**
 * Abre el selector de contactos del sistema sin pedir `READ_CONTACTS`.
 *
 * El selector devuelve el URI del contacto elegido y la app lo consulta con el
 * permiso temporal que concede la actividad de contactos. Si la lectura falla
 * se avisa con [alFallar]; cancelar el selector no dispara ningún callback.
 */
@Composable
fun rememberSelectorDeContacto(
    alElegir: (ContactoElegido) -> Unit,
    alFallar: () -> Unit = {},
): () -> Unit {
    val resolvedor = LocalContext.current.contentResolver
    val lanzador =
        rememberLauncherForActivityResult(ActivityResultContracts.PickContact()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            val contacto = leerContacto(resolvedor, uri)
            if (contacto == null) alFallar() else alElegir(contacto)
        }
    return { lanzador.launch(null) }
}

/**
 * Lee nombre, teléfono y correo del contacto elegido.
 *
 * Cualquier error (incluido `SecurityException` si el proveedor no concede el
 * URI) se traduce en `null` para que la pantalla no se cierre.
 */
internal fun leerContacto(
    resolvedor: ContentResolver,
    uri: Uri,
): ContactoElegido? =
    try {
        val columnas = arrayOf(ContactsContract.Contacts.DISPLAY_NAME, ContactsContract.Contacts._ID)
        val (nombre, id) =
            resolvedor.query(uri, columnas, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return null
                cursor.getString(0)?.trim().orEmpty() to cursor.getString(1)
            } ?: return null
        if (nombre.isBlank() || id.isNullOrBlank()) {
            null
        } else {
            ContactoElegido(
                nombre = nombre,
                telefono = buscarTelefono(resolvedor, id),
                correo = buscarCorreo(resolvedor, id),
            )
        }
    } catch (_: Exception) {
        null
    }

private fun buscarTelefono(
    resolvedor: ContentResolver,
    idContacto: String,
): String? =
    consultarDato(
        resolvedor = resolvedor,
        uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
        columna = ContactsContract.CommonDataKinds.Phone.NUMBER,
        idContacto = idContacto,
    )

private fun buscarCorreo(
    resolvedor: ContentResolver,
    idContacto: String,
): String? =
    consultarDato(
        resolvedor = resolvedor,
        uri = ContactsContract.CommonDataKinds.Email.CONTENT_URI,
        columna = ContactsContract.CommonDataKinds.Email.ADDRESS,
        idContacto = idContacto,
    )

private fun consultarDato(
    resolvedor: ContentResolver,
    uri: Uri,
    columna: String,
    idContacto: String,
): String? =
    try {
        resolvedor
            .query(
                uri,
                arrayOf(columna),
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID}=?",
                arrayOf(idContacto),
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.trim()?.takeIf(String::isNotEmpty) else null
            }
    } catch (_: Exception) {
        null
    }
