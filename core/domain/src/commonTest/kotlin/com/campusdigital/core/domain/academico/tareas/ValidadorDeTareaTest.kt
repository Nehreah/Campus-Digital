package com.campusdigital.core.domain.academico.tareas

import com.campusdigital.core.common.resultado.Resultado
import com.campusdigital.core.model.academico.MesAcademico
import com.campusdigital.core.model.academico.PeriodoAcademico
import com.campusdigital.core.model.academico.tareas.Anexo
import com.campusdigital.core.model.academico.tareas.Companero
import com.campusdigital.core.model.academico.tareas.EstadoDeTarea
import com.campusdigital.core.model.academico.tareas.ModalidadDeTarea
import com.campusdigital.core.model.academico.tareas.Tarea
import com.campusdigital.core.model.academico.tareas.TipoDeAnexo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Pruebas de las reglas de validación de tareas (plan 6.6 y 8.5.3). */
class ValidadorDeTareaTest {
    @Test
    fun `una tarea completa es valida`() {
        val tarea =
            tarea(
                modalidad = ModalidadDeTarea.GRUPO,
                companeros = listOf(Companero("Ana Pérez", telefono = "+57 300 123 4567")),
                anexos =
                    listOf(
                        Anexo(TipoDeAnexo.ENLACE, url = "https://example.com/lectura"),
                        Anexo(TipoDeAnexo.PDF, nombreArchivo = "guia.pdf", tamanoBytes = 1024),
                    ),
                pesoPorcentaje = 20,
                nota = 4.5,
            )

        assertIs<Resultado.Exito<Tarea>>(ValidadorDeTarea.validar(tarea))
    }

    @Test
    fun `el titulo es obligatorio y tiene limite`() {
        assertEquals("titulo_vacio", codigo(tarea(titulo = "   ")))
        assertEquals("titulo_largo", codigo(tarea(titulo = "a".repeat(ValidadorDeTarea.TITULO_MAXIMO + 1))))
    }

    @Test
    fun `la fecha de entrega debe existir en el calendario`() {
        assertEquals("fecha_entrega_invalida", codigo(tarea(fecha = "2026-02-30T23:59")))
        assertEquals("fecha_entrega_invalida", codigo(tarea(fecha = "2026-12-15")))
        assertEquals("fecha_entrega_invalida", codigo(tarea(fecha = "2026-12-15T24:00")))
    }

    @Test
    fun `febrero bisiesto si es valido`() {
        assertIs<Resultado.Exito<Tarea>>(ValidadorDeTarea.validar(tarea(fecha = "2028-02-29T23:59")))
    }

    @Test
    fun `el peso y la nota respetan sus rangos`() {
        assertEquals("peso_invalido", codigo(tarea(pesoPorcentaje = 101)))
        assertEquals("peso_invalido", codigo(tarea(pesoPorcentaje = -1)))
        assertEquals("nota_invalida", codigo(tarea(nota = 5.1)))
        assertEquals("nota_invalida", codigo(tarea(nota = -0.1)))
    }

    @Test
    fun `interpretarNota distingue vacio valido y error sin truncar`() {
        assertEquals(Resultado.Exito(null), ValidadorDeTarea.interpretarNota(""))
        assertEquals(Resultado.Exito(null), ValidadorDeTarea.interpretarNota("   "))
        assertEquals(Resultado.Exito(0.0), ValidadorDeTarea.interpretarNota("0"))
        assertEquals(Resultado.Exito(5.0), ValidadorDeTarea.interpretarNota("5"))
        assertEquals(Resultado.Exito(4.5), ValidadorDeTarea.interpretarNota("4.5"))
        assertEquals(Resultado.Exito(4.5), ValidadorDeTarea.interpretarNota("4,5"))
        assertIs<Resultado.Fallo>(ValidadorDeTarea.interpretarNota("4,,5"))
        assertIs<Resultado.Fallo>(ValidadorDeTarea.interpretarNota("5,01"))
        assertIs<Resultado.Fallo>(ValidadorDeTarea.interpretarNota("4.555"))
        assertIs<Resultado.Fallo>(ValidadorDeTarea.interpretarNota("123456789"))
        assertIs<Resultado.Fallo>(ValidadorDeTarea.interpretarPeso("2000"))
        assertEquals(Resultado.Exito(25), ValidadorDeTarea.interpretarPeso("25"))
    }

    @Test
    fun `una tarea individual no lleva companeros`() {
        assertEquals(
            "companeros_en_individual",
            codigo(tarea(companeros = listOf(Companero("Ana")))),
        )
    }

    @Test
    fun `una tarea grupal admite hasta diez companeros`() {
        val companeros = (1..ValidadorDeTarea.COMPANEROS_MAXIMOS).map { Companero("Compañero $it") }
        assertIs<Resultado.Exito<Tarea>>(
            ValidadorDeTarea.validar(tarea(modalidad = ModalidadDeTarea.GRUPO, companeros = companeros)),
        )

        assertEquals(
            "demasiados_companeros",
            codigo(
                tarea(
                    modalidad = ModalidadDeTarea.GRUPO,
                    companeros = companeros + Companero("Uno más"),
                ),
            ),
        )
    }

    @Test
    fun `los contactos del companero se validan`() {
        val pareja = listOf(Companero("Ana", telefono = "abc"))
        assertEquals(
            "telefono_invalido",
            codigo(tarea(modalidad = ModalidadDeTarea.GRUPO, companeros = pareja)),
        )

        val correoMalo = listOf(Companero("Ana", correo = "ana@"))
        assertEquals(
            "correo_invalido",
            codigo(tarea(modalidad = ModalidadDeTarea.GRUPO, companeros = correoMalo)),
        )
    }

    @Test
    fun `un enlace debe ser https`() {
        val anexo = Anexo(TipoDeAnexo.ENLACE, url = "http://example.com")

        assertEquals("url_solo_https", codigo(tarea(anexos = listOf(anexo))))
    }

    @Test
    fun `un archivo de mas de diez megas se rechaza`() {
        val anexo =
            Anexo(
                TipoDeAnexo.PDF,
                nombreArchivo = "grande.pdf",
                tamanoBytes = ValidadorDeTarea.TAMANO_MAXIMO_ANEXO_BYTES + 1,
            )

        assertEquals("anexo_demasiado_grande", codigo(tarea(anexos = listOf(anexo))))
    }

    @Test
    fun `el total de anexos no pasa de cien megas`() {
        val anexos =
            (1..12).map {
                Anexo(
                    TipoDeAnexo.PDF,
                    nombreArchivo = "parte-$it.pdf",
                    tamanoBytes = 9L * 1024 * 1024,
                )
            }

        assertEquals("anexos_demasiado_grandes", codigo(tarea(anexos = anexos)))
    }

    @Test
    fun `una entrega necesita fecha real coherente`() {
        assertEquals(
            "entrega_sin_fecha",
            codigo(tarea(estado = EstadoDeTarea.ENTREGADA)),
        )
        assertEquals(
            "fecha_real_sin_entrega",
            codigo(tarea(fechaEntregaReal = "2026-12-14T18:00")),
        )
    }

    private fun codigo(tarea: Tarea): String = assertIs<Resultado.Fallo>(ValidadorDeTarea.validar(tarea)).error.codigo

    @Suppress("LongParameterList")
    private fun tarea(
        titulo: String = "Taller de prueba",
        fecha: String = "2026-12-15T23:59",
        estado: EstadoDeTarea = EstadoDeTarea.PENDIENTE,
        fechaEntregaReal: String? = null,
        modalidad: ModalidadDeTarea = ModalidadDeTarea.INDIVIDUAL,
        companeros: List<Companero> = emptyList(),
        anexos: List<Anexo> = emptyList(),
        pesoPorcentaje: Int? = null,
        nota: Double? = null,
    ): Tarea =
        Tarea(
            id = "tarea-1",
            periodo = periodo,
            codigo = "402181M",
            grupo = "01",
            titulo = titulo,
            fechaEntrega = fecha,
            estado = estado,
            fechaEntregaReal = fechaEntregaReal,
            modalidad = modalidad,
            companeros = companeros,
            anexos = anexos,
            pesoPorcentaje = pesoPorcentaje,
            nota = nota,
        )

    private companion object {
        val periodo =
            PeriodoAcademico(
                anioInicio = 2026,
                mesInicio = MesAcademico.AGOSTO,
                anioFin = 2026,
                mesFin = MesAcademico.DICIEMBRE,
            )
    }
}
