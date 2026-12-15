package com.campusdigital.core.domain.actualizaciones

/**
 * Comparación semántica `MAYOR.MENOR.PARCHE` con soporte de sufijos (`-beta`, `+1`)
 * y código numérico de versión Android (`versionCode`, plan 8.11 y 10.1).
 */
data class VersionSemantica(
    val mayor: Int,
    val menor: Int,
    val parche: Int,
) : Comparable<VersionSemantica> {
    init {
        require(mayor >= 0 && menor >= 0 && parche >= 0) { "La versión no puede ser negativa." }
    }

    override fun compareTo(other: VersionSemantica): Int =
        compareValuesBy(this, other, VersionSemantica::mayor, VersionSemantica::menor, VersionSemantica::parche)

    override fun toString(): String = "$mayor.$menor.$parche"

    companion object {
        private val PATRON = Regex("^v?(\\d+)\\.(\\d+)(?:\\.(\\d+))?(?:[-+].*)?$")

        fun analizar(texto: String): VersionSemantica? {
            val coincidencia = PATRON.matchEntire(texto.trim()) ?: return null
            val mayor = coincidencia.groupValues[1].toIntOrNull() ?: return null
            val menor = coincidencia.groupValues[2].toIntOrNull() ?: return null
            val parcheTexto = coincidencia.groupValues[3]
            val parche = if (parcheTexto.isEmpty()) 0 else parcheTexto.toIntOrNull() ?: return null
            return VersionSemantica(mayor = mayor, menor = menor, parche = parche)
        }

        fun hayActualizacion(
            actualNombre: String,
            actualCodigo: Int,
            remotaNombre: String,
            remotoCodigo: Int,
        ): Boolean {
            if (remotoCodigo <= 0 || actualCodigo <= 0) return false
            if (remotoCodigo > actualCodigo) return true
            val actual = analizar(actualNombre) ?: return false
            val remota = analizar(remotaNombre) ?: return false
            return remota > actual
        }
    }
}
