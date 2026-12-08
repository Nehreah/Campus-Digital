package com.campusdigital.core.database

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/** Nombre del archivo de la base en el almacenamiento privado de la app. */
const val NOMBRE_BASE: String = "campusdigital.db"

/**
 * Crea el driver de la base de datos (plan 2.2).
 *
 * Es el único punto que conoce Android: en la fase 2.3 este factor sustituye
 * `AndroidSqliteDriver` por uno cifrado con SQLCipher y el repositorio no se
 * entera.
 */
class FactoriaDeDriver(
    private val contexto: Context,
) {
    fun crear(): SqlDriver =
        AndroidSqliteDriver(
            schema = CampusDigitalBase.Schema,
            context = contexto,
            name = NOMBRE_BASE,
        )
}
