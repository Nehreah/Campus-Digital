package com.campusdigital.core.designsystem.memoria

/** ARGB opaco. Valores de trabajo del plan móvil, no colores oficiales. */
internal data class PaletaMemoria(
    val fondo: Long,
    val superficie: Long,
    val texto: Long,
    val textoSecundario: Long,
    val primario: Long,
    val sobrePrimario: Long,
    val seleccionado: Long,
    val sobreSeleccionado: Long,
    val territorio: Long,
    val sobreTerritorio: Long,
    val territorioSuave: Long,
    val sobreTerritorioSuave: Long,
    val coleccion: Long,
    val sobreColeccion: Long,
    val borde: Long,
    val error: Long,
    val sobreError: Long,
)

internal val MemoriaClara = PaletaMemoria(
    fondo = 0xFFF7F6F2,
    superficie = 0xFFFFFDF9,
    texto = 0xFF1F1F27,
    textoSecundario = 0xFF595762,
    primario = 0xFF5840C6,
    sobrePrimario = 0xFFFFFFFF,
    seleccionado = 0xFFECE6FA,
    sobreSeleccionado = 0xFF392485,
    territorio = 0xFF1F644C,
    sobreTerritorio = 0xFFFFFFFF,
    territorioSuave = 0xFFE8F0DB,
    sobreTerritorioSuave = 0xFF244D32,
    coleccion = 0xFFD6AC72,
    sobreColeccion = 0xFF3A250B,
    borde = 0xFF85818B,
    error = 0xFF9B1C1C,
    sobreError = 0xFFFFFFFF,
)

internal val MemoriaOscura = PaletaMemoria(
    fondo = 0xFF11111B,
    superficie = 0xFF1F1F27,
    texto = 0xFFF7F6F2,
    textoSecundario = 0xFFCEC9D4,
    primario = 0xFFC3B5FF,
    sobrePrimario = 0xFF24165E,
    seleccionado = 0xFF392B65,
    sobreSeleccionado = 0xFFF1EAFF,
    territorio = 0xFFA4D5B9,
    sobreTerritorio = 0xFF102F20,
    territorioSuave = 0xFF263D30,
    sobreTerritorioSuave = 0xFFD4ECC9,
    coleccion = 0xFFD6AC72,
    sobreColeccion = 0xFF3A250B,
    borde = 0xFF9B96A4,
    error = 0xFFFFB4AB,
    sobreError = 0xFF690005,
)

/** Verde hoja del mockup: solo ilustración/acento, no texto sobre marfil. */
internal const val VerdeHojaMemoria = 0xFF83A94EL

object MedidasMemoria {
    const val TACTIL_MINIMA = 48
    const val MARGEN = 16
    const val ESPACIO = 12
    const val RADIO = 16
}
