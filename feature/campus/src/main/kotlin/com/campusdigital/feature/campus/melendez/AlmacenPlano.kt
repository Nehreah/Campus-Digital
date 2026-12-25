package com.campusdigital.feature.campus.melendez

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Una sola red inmutable por proceso. Nunca se conserva una Activity, posición o matrícula. */
internal object AlmacenPlano {
    private val lectura = Mutex()
    private val escritura = Mutex()
    private var base: Campus? = null

    suspend fun abrir(contexto: Context): Campus = withContext(Dispatchers.IO) {
        lectura.withLock {
            base ?: run {
                val bytes = contexto.assets.open("psicoruta/melendez.tsv").use { it.readBytes() }
                val huella = MessageDigest.getInstance("SHA-256").digest(bytes)
                    .joinToString("") { "%02x".format(it.toInt() and 255) }
                require(huella == Campus.SHA)
                Campus(bytes.decodeToString(throwOnInvalidSequence = true).reader()).also { base = it }
            }
        }
    }

    private fun local(ctx: Context) = File(ctx.noBackupFilesDir, Paquete.NOMBRE)

    suspend fun detalle(ctx: Context): File? = withContext(Dispatchers.IO) {
        escritura.withLock { local(ctx).takeIf(Paquete::valido) }
    }

    suspend fun importar(ctx: Context, uri: Uri): File = withContext(Dispatchers.IO) {
        val sesion = currentCoroutineContext()
        escritura.withLock {
            val destino = local(ctx)
            requireNotNull(ctx.contentResolver.openInputStream(uri)).use { entrada ->
                Paquete.instalar(destino, entrada, { archivo ->
                    SQLiteDatabase.openDatabase(archivo.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                        db.rawQuery("SELECT count(*) FROM tiles WHERE zoom_level BETWEEN 15 AND 19", null)
                            .use { require(it.moveToFirst() && it.getInt(0) == 499) }
                    }
                }) { sesion.ensureActive() }
            }
            destino
        }
    }

    suspend fun borrar(ctx: Context) = withContext(Dispatchers.IO) {
        escritura.withLock {
            val archivo = local(ctx)
            check(!archivo.exists() || archivo.delete())
        }
    }
}
