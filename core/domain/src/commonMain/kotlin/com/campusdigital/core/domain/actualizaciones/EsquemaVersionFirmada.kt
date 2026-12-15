package com.campusdigital.core.domain.actualizaciones

/** Versión del esquema de `version.json` firmado para el sabor `foss` (plan 10.1). */
const val SCHEMA_VERSION_APP_V1 = 1

/** Límite superior en bytes para `version.json` antes de analizarlo. */
const val TAMANO_MAXIMO_VERSION_BYTES = 32 * 1024

/** Metadatos firmados de la última versión publicada en canales `foss`. */
data class VersionPublicada(
    val schema: Int,
    val versionCode: Int,
    val versionName: String,
    val urlDescarga: String,
    val notas: String,
    val sha256Apk: String,
    val critica: Boolean,
    val kid: String,
    val generadoEpochSeg: Long,
    val expiraEpochSeg: Long? = null,
)
