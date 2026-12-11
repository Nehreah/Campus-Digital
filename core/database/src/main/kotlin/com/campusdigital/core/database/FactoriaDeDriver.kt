package com.campusdigital.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.campusdigital.core.security.claves.ProveedorDeClave
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

/** Nombre del archivo de la base en el almacenamiento privado de la app. */
const val NOMBRE_BASE: String = "campusdigital.db"

/**
 * Crea el driver cifrado de la base de datos (fases 2.2 y 2.3).
 *
 * Es el único punto que conoce Android y SQLCipher; el repositorio solo ve
 * `CampusDigitalBase`. La clave llega de [ProveedorDeClave], que la guarda
 * envuelta con el Keystore, así que aquí nunca se persiste en claro.
 */
class FactoriaDeDriver(
    private val contexto: Context,
    private val proveedorDeClave: ProveedorDeClave,
    private val nombreBase: String = NOMBRE_BASE,
) {
    fun crear(): SqlDriver {
        cargarBibliotecaNativa()
        return AndroidSqliteDriver(
            schema = CampusDigitalBase.Schema,
            context = contexto,
            name = nombreBase,
            factory = SupportOpenHelperFactory(proveedorDeClave.obtenerClave()),
            callback =
                object : AndroidSqliteDriver.Callback(CampusDigitalBase.Schema) {
                    override fun onConfigure(db: SupportSQLiteDatabase) {
                        super.onConfigure(db)
                        db.setForeignKeyConstraintsEnabled(true)
                    }
                },
        )
    }

    private fun cargarBibliotecaNativa() {
        // SQLCipher trae su propio SQLite nativo; Android no lo enlaza solo.
        System.loadLibrary("sqlcipher")
    }
}
