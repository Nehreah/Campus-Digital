package com.campusdigital.core.database.respaldo

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import com.campusdigital.core.database.CampusDigitalBase
import com.campusdigital.core.security.respaldo.ArchivoRespaldo
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Exportación lógica: utiliza el mismo driver y no copia claves ni páginas SQLCipher. */
class RespaldoSql(private val abrir: () -> Pair<CampusDigitalBase, SqlDriver>) {
    suspend fun exportar(salida: OutputStream, frase: CharArray) = withContext(Dispatchers.IO) {
        val contexto = currentCoroutineContext()
        val (base, driver) = abrir()
        ArchivoRespaldo.escribir(salida, frase) { escritor ->
            base.transaction {
                comprobarEsquema(driver)
                tablasRespaldo.forEachIndexed { indice, tabla ->
                    escritor.registro(byteArrayOf(1, indice.toByte()))
                    driver.executeQuery(null, tabla.seleccion, { cursor ->
                        while (cursor.next().value) {
                            contexto.ensureActive()
                            val valores = tabla.columnas.mapIndexed { i, columna ->
                                when (columna.tipo) {
                                    'T' -> cursor.getString(i)
                                    'I' -> cursor.getLong(i)
                                    'R' -> cursor.getDouble(i)
                                    'B' -> cursor.getBytes(i)
                                    else -> error("Tipo desconocido")
                                }
                            }
                            val datos = codificarFila(tabla, valores)
                            try { escritor.registro(datos) } finally { datos.fill(0) }
                        }
                        QueryResult.Value(Unit)
                    }, 0).value
                    escritor.registro(byteArrayOf(2))
                }
            }
        }
    }

    /** Cualquier excepción, incluso un terminador ausente, revierte el reemplazo completo. */
    suspend fun restaurar(entrada: InputStream, frase: CharArray): List<String> = withContext(Dispatchers.IO) {
        val contexto = currentCoroutineContext()
        val (base, driver) = abrir()
        var idsPrevios = emptyList<String>()
        ArchivoRespaldo.leer(entrada, frase) { lector ->
            base.transaction {
                comprobarEsquema(driver)
                idsPrevios = driver.executeQuery(null, "SELECT id FROM tarea", { cursor ->
                    val ids = mutableListOf<String>()
                    while (cursor.next().value) ids.add(requireNotNull(cursor.getString(0)))
                    QueryResult.Value(ids.toList())
                }, 0).value
                tablasRespaldoOriginales.asReversed().forEach { driver.execute(null, "DELETE FROM ${it.nombre}", 0).value }
                fun restaurarTabla(indice: Int, tabla: Tabla, inicio: ByteArray?) {
                    contexto.ensureActive()
                    require(inicio?.contentEquals(byteArrayOf(1, indice.toByte())) == true)
                    while (true) {
                        contexto.ensureActive()
                        val datos = requireNotNull(lector.registro())
                        if (datos.contentEquals(byteArrayOf(2))) break
                        try {
                            val valores = decodificarFila(tabla, datos)
                            try {
                                driver.execute(null, tabla.insercion, valores.size) {
                                    tabla.columnas.forEachIndexed { i, columna ->
                                        when (columna.tipo) {
                                            'T' -> bindString(i, valores[i] as String?)
                                            'I' -> bindLong(i, valores[i] as Long?)
                                            'R' -> bindDouble(i, valores[i] as Double?)
                                            'B' -> bindBytes(i, valores[i] as ByteArray?)
                                        }
                                    }
                                }.value
                            } finally { valores.filterIsInstance<ByteArray>().forEach { it.fill(0) } }
                        } finally { datos.fill(0) }
                    }
                }
                tablasRespaldoOriginales.forEachIndexed { i, tabla -> restaurarTabla(i, tabla, lector.registro()) }
                // Un terminador AEAD válido tras las diez tablas identifica una copia antigua.
                // No borrar progreso que esa versión no podía representar.
                val extension = lector.registro()
                if (extension != null) {
                    tablasProgresoMemoria.asReversed().forEach { driver.execute(null, "DELETE FROM ${it.nombre}", 0).value }
                    tablasProgresoMemoria.forEachIndexed { i, tabla ->
                        restaurarTabla(tablasRespaldoOriginales.size + i, tabla, if (i == 0) extension else lector.registro())
                    }
                }
                lector.comprobarFin()
                comprobarDatos(driver)
                contexto.ensureActive()
            }
        }
        idsPrevios
    }

    private fun numero(driver: SqlDriver, sql: String): Long = driver.executeQuery(null, sql, { cursor ->
        check(cursor.next().value)
        QueryResult.Value(requireNotNull(cursor.getLong(0)))
    }, 0).value

    private fun comprobarEsquema(driver: SqlDriver) {
        require(numero(driver, "PRAGMA user_version") == 8L) { "Esquema no compatible" }
    }

    private fun comprobarDatos(driver: SqlDriver) {
        require(numero(driver, "SELECT COUNT(*) FROM perfil WHERE id=1 AND length(trim(nombre))>0 AND semestre>=1") == 1L)
        require(numero(driver, "SELECT COUNT(*) FROM periodo WHERE mes_inicio NOT BETWEEN 1 AND 12 OR mes_fin NOT BETWEEN 1 AND 12") == 0L)
        require(numero(driver, "SELECT COUNT(*) FROM tarea WHERE estado NOT IN ('PENDIENTE','EN_CURSO','ENTREGADA') OR prioridad NOT IN ('BAJA','MEDIA','ALTA') OR tipo NOT IN ('TALLER','QUIZ','PARCIAL','PROYECTO','LECTURA','LABORATORIO','OTRO') OR modalidad NOT IN ('INDIVIDUAL','GRUPO') OR recordatorio NOT IN ('NINGUNO','TRES_HORAS_ANTES','UN_DIA_ANTES','PERSONALIZADO')") == 0L)
        require(numero(driver, "SELECT COUNT(*) FROM anexo_de_tarea WHERE tipo NOT IN ('PDF','IMAGEN','ENLACE') OR tamano_bytes<0 OR (tipo='ENLACE' AND (url IS NULL OR lower(url) NOT LIKE 'https://%'))") == 0L)
        require(numero(driver, "SELECT COALESCE(SUM(tamano),0) FROM archivo_anexo") <= 100L * 1024 * 1024)
        require(numero(driver, "SELECT COUNT(*) FROM archivo_anexo WHERE tamano NOT BETWEEN 1 AND 10485760 OR (mime!='application/pdf' AND mime NOT LIKE 'image/%')") == 0L)
        require(numero(driver, "SELECT COUNT(*) FROM fragmento_de_anexo f JOIN archivo_anexo a ON a.id=f.archivo_id WHERE f.posicion<0 OR f.posicion>=((a.tamano+262143)/262144) OR length(f.datos)!=min(262144,a.tamano-f.posicion*262144)") == 0L)
        require(numero(driver, "SELECT COUNT(*) FROM archivo_anexo a WHERE a.tamano!=(SELECT COALESCE(SUM(length(f.datos)),0) FROM fragmento_de_anexo f WHERE f.archivo_id=a.id)") == 0L)
        require(numero(driver, "SELECT COUNT(*) FROM anexo_de_tarea x JOIN archivo_anexo a ON a.id=x.archivo_id WHERE x.tarea_id!=a.tarea_id OR x.tamano_bytes!=a.tamano") == 0L)
        require(driver.executeQuery(null, "PRAGMA foreign_key_check", { cursor -> QueryResult.Value(!cursor.next().value) }, 0).value)
    }
}

internal fun codificarFila(tabla: Tabla, valores: List<Any?>): ByteArray {
    require(valores.size == tabla.columnas.size)
    val buffer = ByteArrayOutputStream()
    DataOutputStream(buffer).use { out ->
        out.writeByte(3)
        tabla.columnas.zip(valores).forEach { (columna, valor) ->
            out.writeBoolean(valor != null)
            if (valor == null) require(columna.admiteNulo) else when (columna.tipo) {
                'T' -> out.escribirBytes((valor as String).toByteArray(Charsets.UTF_8), 128 * 1024)
                'B' -> out.escribirBytes(valor as ByteArray, 256 * 1024)
                'I' -> out.writeLong(valor as Long)
                'R' -> { require((valor as Double).isFinite()); out.writeDouble(valor) }
                else -> error("Tipo desconocido")
            }
            require(buffer.size() <= ArchivoRespaldo.MAX_REGISTRO)
        }
    }
    return buffer.toByteArray()
}

internal fun decodificarFila(tabla: Tabla, datos: ByteArray): List<Any?> {
    val entrada = DataInputStream(ByteArrayInputStream(datos))
    require(entrada.readUnsignedByte() == 3)
    val valores = tabla.columnas.map { columna ->
        when (entrada.readUnsignedByte()) {
            0 -> { require(columna.admiteNulo); null }
            1 -> when (columna.tipo) {
                'T' -> Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(entrada.leerBytes(128 * 1024))).toString()
                'B' -> entrada.leerBytes(256 * 1024)
                'I' -> entrada.readLong()
                'R' -> entrada.readDouble().also { require(it.isFinite()) }
                else -> error("Tipo desconocido")
            }
            else -> error("Marcador inválido")
        }
    }
    require(entrada.read() == -1)
    return valores
}

private fun DataOutputStream.escribirBytes(datos: ByteArray, maximo: Int) {
    require(datos.size <= maximo)
    writeInt(datos.size)
    write(datos)
}

private fun DataInputStream.leerBytes(maximo: Int): ByteArray {
    val longitud = readInt()
    require(longitud in 0..maximo)
    return ByteArray(longitud).also { readFully(it) }
}
