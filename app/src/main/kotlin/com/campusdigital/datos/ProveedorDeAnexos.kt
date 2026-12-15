package com.campusdigital.datos

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Binder
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.Process
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.OsConstants
import com.campusdigital.AplicacionCampusDigital
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.database.AlmacenDeAnexosSql
import kotlinx.coroutines.runBlocking
import java.io.FileNotFoundException

/** Sirve copias de solo lectura, con desplazamiento para los visores PDF y sin archivos en claro. */
class ProveedorDeAnexos : ContentProvider() {
    private val almacen get() =
        (
            requireNotNull(
                context,
            ).applicationContext as AplicacionCampusDigital
        ).componente.almacenDeAnexos
    private val hilo by lazy { HandlerThread("Lectura de anexos").apply { start() } }

    override fun onCreate(): Boolean = true

    override fun getType(uri: Uri): String? {
        if (!lecturaAutorizada(uri)) return null
        return ficha(uri)?.mime
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        if (!lecturaAutorizada(uri)) return null
        val ficha = ficha(uri) ?: return null
        val columnas = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        return MatrixCursor(columnas).apply {
            addRow(
                columnas.map { columna ->
                    when (columna) {
                        OpenableColumns.DISPLAY_NAME -> ficha.nombre
                        OpenableColumns.SIZE -> ficha.tamano
                        else -> null
                    }
                },
            )
        }
    }

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor {
        if (!lecturaAutorizada(uri)) throw FileNotFoundException("Adjunto no disponible.")
        val id = idDe(uri)
        if (mode != "r" || id == null) throw FileNotFoundException("Adjunto no disponible.")
        val tamano = ficha(uri)?.tamano ?: throw FileNotFoundException("Adjunto no disponible.")
        val almacenamiento = requireNotNull(requireNotNull(context).getSystemService(StorageManager::class.java))
        return almacenamiento.openProxyFileDescriptor(
            ParcelFileDescriptor.MODE_READ_ONLY,
            DescriptorDeAnexo(almacen, id, tamano),
            Handler(hilo.looper),
        )
    }

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri = throw UnsupportedOperationException()

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException()

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = throw UnsupportedOperationException()

    // Comprobar también metadatos y llamadas directas, además del control del manifiesto.
    private fun lecturaAutorizada(uri: Uri): Boolean {
        val ctx = requireNotNull(context)
        if (uri.scheme != "content" || uri.authority != "${ctx.packageName}.anexos" || idDe(uri) == null) return false
        val uid = Binder.getCallingUid()
        return uid == Process.myUid() ||
            ctx.checkUriPermission(uri, Binder.getCallingPid(), uid, Intent.FLAG_GRANT_READ_URI_PERMISSION) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun ficha(uri: Uri) =
        idDe(uri)?.let { id ->
            (runBlocking { almacen.ficha(id) } as? Resultado.Exito)?.valor
        }

    private fun idDe(uri: Uri): String? = uri.pathSegments.singleOrNull()?.takeIf { it.matches(formatoId) }

    private class DescriptorDeAnexo(
        private val almacen: AlmacenDeAnexosSql,
        private val id: String,
        private val tamano: Long,
    ) : ProxyFileDescriptorCallback() {
        override fun onGetSize(): Long = tamano

        override fun onRead(
            offset: Long,
            size: Int,
            data: ByteArray,
        ): Int =
            when (val lectura = runBlocking { almacen.leer(id, offset, data, size) }) {
                is Resultado.Exito -> lectura.valor
                is Resultado.Fallo -> throw ErrnoException("leer", OsConstants.EIO)
            }

        override fun onRelease() = Unit
    }

    private companion object {
        val formatoId = Regex("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
    }
}
