package com.campusdigital.core.domain.academico.horario

import com.campusdigital.core.common.resultado.ErrorDeOperacion
import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.AsignaturaCursada
import com.campusdigital.core.model.academico.BloqueHorario
import com.campusdigital.core.model.academico.DiaDeHorario
import com.campusdigital.core.model.academico.EstadoAsignatura
import com.campusdigital.core.model.academico.MatriculaSemestre
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.TipoDeBloqueHorario

/** Asignatura matriculada con los bloques que le corresponden en la fuente. */
data class AsignaturaEnHorario(
    val asignatura: AsignaturaCursada,
    val bloques: List<BloqueHorario>,
) {
    /** Tiene filas, pero ninguna con día y hora. */
    val sinHorarioFijo: Boolean
        get() = bloques.isNotEmpty() && bloques.all { it.tipo == TipoDeBloqueHorario.SIN_HORARIO }

    /** Bloques que se pueden dibujar en la rejilla. */
    val bloquesConHora: List<BloqueHorario>
        get() = bloques.filter { it.dia != null && it.inicio != null && it.fin != null }

    /**
     * Práctica que ocupa el día completo (plan 8.6).
     *
     * El SIRA marca estas filas como `PRACTICA` y su rango dura ocho horas o
     * más. Se muestran aparte para que no parezcan una clase normal.
     */
    val practicasDeDiaCompleto: List<BloqueHorario>
        get() =
            bloquesConHora.filter { bloque ->
                bloque.tipo == TipoDeBloqueHorario.PRACTICA &&
                    requireNotNull(bloque.fin) - requireNotNull(bloque.inicio) >= 8
            }

    /** Tiene clase, pero la fuente no trae ni edificio ni aula. */
    val sinEspacio: Boolean
        get() =
            bloquesConHora.isNotEmpty() &&
                bloquesConHora.all { it.edificio.isNullOrBlank() && it.aula.isNullOrBlank() }
}

/** Dos bloques de la misma jornada cuyas horas se cruzan. */
data class ChoqueHorario(
    val dia: DiaDeHorario,
    val primero: BloqueHorario,
    val segundo: BloqueHorario,
)

/**
 * Resultado de cruzar una matrícula con el horario del periodo.
 *
 * [sinHorarioEnLaFuente] son las asignaturas matriculadas que no aparecen en el
 * JSON (el archivo puede estar incompleto); [sinHorarioFijo] son las que sí
 * aparecen, pero solo con filas «—».
 */
data class HorarioEmparejado(
    val periodo: PeriodoAcademico,
    val asignaturas: List<AsignaturaEnHorario>,
    val choques: List<ChoqueHorario>,
) {
    val conHorario: List<AsignaturaEnHorario>
        get() = asignaturas.filter { it.bloques.isNotEmpty() && !it.sinHorarioFijo }

    val sinHorarioFijo: List<AsignaturaEnHorario>
        get() = asignaturas.filter(AsignaturaEnHorario::sinHorarioFijo)

    val sinHorarioEnLaFuente: List<AsignaturaEnHorario>
        get() = asignaturas.filter { it.bloques.isEmpty() }

    /** Asignaturas con al menos una práctica de día completo. */
    val practicasDeDiaCompleto: List<AsignaturaEnHorario>
        get() = asignaturas.filter { it.practicasDeDiaCompleto.isNotEmpty() }

    /** Asignaturas cuyas clases no tienen edificio ni aula asignados. */
    val sinEspacio: List<AsignaturaEnHorario>
        get() = asignaturas.filter { it.sinEspacio }
}

/**
 * Cruza las asignaturas no canceladas de [matricula] con [bloques] (plan 6.3).
 *
 * La unión es periodo + código + grupo. Si el código del JSON trae sufijo M o C
 * y el de la matrícula no, se compara la parte numérica; una coincidencia
 * exacta siempre gana y una base ambigua (dos sufijos distintos) no se une.
 */
object EmparejadorDeHorario {
    fun emparejar(
        matricula: MatriculaSemestre,
        bloques: List<BloqueHorario>,
        permitirSinBloques: Boolean = false,
    ): Resultado<HorarioEmparejado> {
        if (bloques.isEmpty() && !permitirSinBloques) {
            return fallo("horario_vacio", "El horario no tiene bloques para emparejar.")
        }
        val periodoDelHorario = bloques.firstOrNull { it.periodo != matricula.periodo }?.periodo
        if (periodoDelHorario != null) {
            return fallo(
                "horario_otro_periodo",
                "El horario es de ${periodoDelHorario.clave} y la matrícula de ${matricula.periodo.clave}.",
            )
        }
        val indexados = bloques.groupBy { it.codigo to it.grupo }
        val asignaturas =
            matricula.asignaturas
                .filter { it.estado == EstadoAsignatura.CURSADA }
                .map { asignatura ->
                    AsignaturaEnHorario(asignatura, bloquesDe(asignatura, indexados, bloques))
                }
        return Resultado.Exito(
            HorarioEmparejado(
                periodo = matricula.periodo,
                asignaturas = asignaturas,
                choques = choquesEntre(asignaturas),
            ),
        )
    }

    private fun bloquesDe(
        asignatura: AsignaturaCursada,
        indexados: Map<Pair<String, String>, List<BloqueHorario>>,
        bloques: List<BloqueHorario>,
    ): List<BloqueHorario> {
        indexados[asignatura.codigo to asignatura.grupo]?.let { return it }
        val base = codigoSinSufijo(asignatura.codigo)
        val candidatos =
            bloques
                .filter { bloque -> bloque.grupo == asignatura.grupo && codigoSinSufijo(bloque.codigo) == base }
                .distinctBy { it.codigo }
        if (candidatos.size != 1) return emptyList()
        val elegido = candidatos.single()
        return bloques.filter { it.codigo == elegido.codigo && it.grupo == asignatura.grupo }
    }

    private fun choquesEntre(asignaturas: List<AsignaturaEnHorario>): List<ChoqueHorario> {
        val bloques = asignaturas.flatMap { it.bloques }.filter { it.inicio != null && it.fin != null }
        val encontrados = mutableListOf<ChoqueHorario>()
        for (primero in bloques.indices) {
            for (segundo in primero + 1 until bloques.size) {
                val a = bloques[primero]
                val b = bloques[segundo]
                if (a.dia == b.dia && a.codigo == b.codigo && a.grupo == b.grupo) continue
                if (seCruzan(a, b)) {
                    encontrados += ChoqueHorario(requireNotNull(a.dia), ordenar(a, b).first, ordenar(a, b).second)
                }
            }
        }
        return encontrados
            .distinctBy { choque -> choque.dia to (choque.primero to choque.segundo) }
            .sortedWith(compareBy({ it.dia }, { it.primero.inicio }, { it.segundo.inicio }))
    }

    private fun seCruzan(
        a: BloqueHorario,
        b: BloqueHorario,
    ): Boolean = a.dia == b.dia && a.inicio!! < b.fin!! && b.inicio!! < a.fin!!

    private fun ordenar(
        a: BloqueHorario,
        b: BloqueHorario,
    ): Pair<BloqueHorario, BloqueHorario> =
        if (compareValuesBy(a, b, { it.inicio }, { it.codigo }, { it.grupo }) <= 0) a to b else b to a

    private fun codigoSinSufijo(codigo: String): String = codigo.removeSuffix("M").removeSuffix("C")

    private fun fallo(
        codigo: String,
        mensaje: String,
    ): Resultado.Fallo = Resultado.Fallo(ErrorDeOperacion(codigo, mensaje))
}
