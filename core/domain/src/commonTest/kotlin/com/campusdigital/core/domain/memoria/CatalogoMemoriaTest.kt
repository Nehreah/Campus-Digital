package com.campusdigital.core.domain.memoria

import com.campusdigital.core.model.memoria.*
import kotlin.test.*

class CatalogoMemoriaTest {
    private val ev = IdMemoria("evento_prueba")
    private val fu = IdMemoria("fuente_prueba")
    private val af = IdMemoria("afirmacion_prueba")
    private val ok = RevisionMemoria(1, EstadoEditorial.APROBADO)
    private val evento = AcontecimientoMemoria(ev, FechaHistorica("2000", FechaParcial(2000)), TerritorioMemoria.COLOMBIA, "Registro sintético", revision = ok)
    private val fuente = FuenteMemoria(fu, "Fuente sintética", emptyList(), TipoFuente.ARCHIVO, "Referencia sintética", notaAcceso = "Archivo de prueba", revision = ok)
    private val afirmacion = AfirmacionMemoria(af, ev, TipoAfirmacion.HECHO, "Texto ficticio para prueba", ok)
    private val evidencia = EvidenciaMemoria(af, fu, PapelEvidencia.RESPALDA, "folio ficticio 1", revision = ok)
    private val base = CatalogoMemoria(acontecimientos = listOf(evento), fuentes = listOf(fuente), afirmaciones = listOf(afirmacion), evidencias = listOf(evidencia), alias = listOf(AliasAcontecimiento("atlas-1", ev)))
    private fun codigos(c: CatalogoMemoria, publicar: Boolean = false) = ValidadorCatalogoMemoria.validar(c, publicar).map { it.codigo }.toSet()

    @Test fun identidadEstable() {
        for (x in listOf("", "A", "a-b", "a__b", "../a", "a ", "a".repeat(97))) assertFailsWith<IllegalArgumentException> { IdMemoria(x) }
        assertEquals(ev, base.resolverAcontecimiento("atlas-1"))
        assertEquals(ev, base.copy(acontecimientos = listOf(evento.copy(titulo = "Otro título"))).resolverAcontecimiento(ev.valor))
        assertNull(base.resolverAcontecimiento("Otro título"))
    }
    @Test fun aliasSinAmbiguedad() {
        val c = base.copy(alias = base.alias + AliasAcontecimiento("atlas-1", ev))
        assertNull(c.resolverAcontecimiento("atlas-1")); assertTrue("duplicado_alias" in codigos(c))
        assertTrue("alias_invalido" in codigos(base.copy(alias = listOf(AliasAcontecimiento(ev.valor, ev)))))
        assertTrue("alias_invalido" in codigos(base.copy(alias = listOf(AliasAcontecimiento("x", IdMemoria("ausente"))))))
    }
    @Test fun calendario() {
        assertEquals(29, FechaParcial(2000, 2, 29).dia)
        for (x in listOf(Triple(1900,2,29), Triple(2001,4,31), Triple(2001,13,1), Triple(0,1,1)))
            assertFailsWith<IllegalArgumentException> { FechaParcial(x.first, x.second, x.third) }
        assertFailsWith<IllegalArgumentException> { FechaParcial(2000, dia = 1) }
    }
    @Test fun precisionYOrden() {
        assertEquals(PrecisionFecha.ANIO, evento.fecha.precision)
        val inicio = assertNotNull(evento.fecha.inicio)
        assertNull(inicio.dia); assertNull(inicio.mes)
        assertEquals(PrecisionFecha.MES, FechaHistorica("febrero", FechaParcial(2000, 2)).precision)
        assertEquals(PrecisionFecha.DIA, FechaHistorica("día", FechaParcial(2000, 2, 1)).precision)
        assertEquals(PrecisionFecha.DESCONOCIDA, FechaHistorica("sin fecha").precision)
        val sinFecha = evento.copy(id = IdMemoria("sin_fecha"), fecha = FechaHistorica("sin fecha"))
        assertEquals(listOf(evento, sinFecha), listOf(sinFecha, evento).sortedWith(ordenCronologicoMemoria))
    }
    @Test fun intervalos() {
        assertTrue(FechaHistorica("intervalo", FechaParcial(2001, 12), FechaParcial(2001)).intervaloValido())
        val inverso = FechaHistorica("intervalo", FechaParcial(2001), FechaParcial(2000))
        assertFalse(inverso.intervaloValido())
        assertTrue("intervalo_invertido" in codigos(base.copy(acontecimientos = listOf(evento.copy(fecha = inverso)))))
        assertFailsWith<IllegalArgumentException> { FechaHistorica("fin", fin = FechaParcial(2001)) }
    }
    @Test fun catalogoAprobado() { assertEquals(emptySet(), codigos(base, true)) }
    @Test fun integridadReferencial() {
        assertTrue("fuente_ausente" in codigos(base.copy(fuentes = emptyList())))
        assertTrue("evento_ausente" in codigos(base.copy(acontecimientos = emptyList())))
        assertTrue("afirmacion_ausente" in codigos(base.copy(afirmaciones = emptyList())))
        assertTrue("duplicado_fuente" in codigos(base.copy(fuentes = listOf(fuente, fuente))))
        assertTrue("duplicado_evidencia" in codigos(base.copy(evidencias = listOf(evidencia, evidencia))))
    }
    @Test fun evidenciaYEstados() {
        assertTrue("afirmacion_sin_respaldo" in codigos(base.copy(evidencias = listOf(evidencia.copy(papel = PapelEvidencia.CONTRADICE)))))
        assertTrue("afirmacion_sin_respaldo" in codigos(base.copy(fuentes = listOf(fuente.copy(revision = RevisionMemoria())))))
        assertTrue("evidencia_sin_localizador_o_fuente_revisada" in codigos(base.copy(evidencias = listOf(evidencia.copy(localizador = "")))))
        assertTrue("evento_sin_hecho_aprobado" in codigos(base.copy(afirmaciones = listOf(afirmacion.copy(tipo = TipoAfirmacion.INTERPRETACION)))))
        val borrador = CatalogoMemoria(acontecimientos = listOf(evento.copy(revision = RevisionMemoria())))
        assertTrue(codigos(borrador).isEmpty()); assertTrue("no_publicable" in codigos(borrador, true))
        val retirado = borrador.copy(acontecimientos = listOf(evento.copy(revision = RevisionMemoria(2, EstadoEditorial.RETIRADO, "Retirado de prueba"))), alias = base.alias)
        assertEquals(ev, retirado.resolverAcontecimiento("atlas-1"))
        assertTrue(codigos(retirado).isEmpty()); assertTrue("no_publicable" in codigos(retirado, true))
    }
    @Test fun fuentesYUrls() {
        for (url in listOf("http://example.org", "https://user@example.org", "https://example.org\\abc", "https://example.org:80", "https://example.org/a b"))
            assertTrue("url_invalida" in codigos(base.copy(fuentes = listOf(fuente.copy(urlOriginal = url)))))
        assertTrue(codigos(base.copy(fuentes = listOf(fuente.copy(urlOriginal = "https://example.org/a?b=2#c"))), true).isEmpty())
        assertTrue("fuente_sin_trazabilidad" in codigos(base.copy(fuentes = listOf(fuente.copy(notaAcceso = "")))))
    }
    @Test fun medios() {
        val m = MedioMemoria(IdMemoria("imagen_prueba"), ev, fu, "medios/a.webp", "Descripción", "Pie", "Autor sintético", "2000", "Licencia de prueba", DerechosMedio.AUTORIZADO, "a".repeat(64), 100, 100, revision = ok)
        assertTrue(codigos(base.copy(medios = listOf(m)), true).isEmpty())
        assertTrue("medio_sin_derechos_o_atribucion" in codigos(base.copy(medios = listOf(m.copy(derechos = DerechosMedio.PENDIENTES)))))
        for (ruta in listOf("../a", "/a", "a//b", "a\\b", "a/%2e%2e")) assertTrue("medio_ruta_o_hash_invalido" in codigos(base.copy(medios = listOf(m.copy(rutaLocal = ruta)))))
        assertTrue("medio_ruta_o_hash_invalido" in codigos(base.copy(medios = listOf(m.copy(sha256 = "a")))))
    }
    @Test fun lugaresYConceptos() {
        val l = LugarMemoria(IdMemoria("lugar_prueba"), evento.territorio, "Lugar", "Descripción", fu, revision = ok)
        val co = ConceptoMemoria(IdMemoria("concepto_prueba"), "Concepto", "Definición", fu, ok)
        val v = VinculoConceptoMemoria(ev, co.id, af, "Explicación", ok)
        val c = base.copy(lugares = listOf(l), conceptos = listOf(co), vinculosConceptos = listOf(v), vinculosLugares = listOf(VinculoLugarMemoria(ev,l.id)))
        assertTrue(codigos(c, true).isEmpty())
        assertTrue("coordenadas_no_publicas_o_invalidas" in codigos(c.copy(lugares = listOf(l.copy(latitud = 1.0, longitud = 1.0)))))
        assertTrue("vinculo_concepto_invalido" in codigos(c.copy(conceptos = emptyList())))
    }
    @Test fun relacionesYVersion() {
        val otro = evento.copy(id = IdMemoria("otro"), revision = RevisionMemoria())
        val r = RelacionMemoria(ev, otro.id, TipoRelacion.TEMATICA, "Fundamento", listOf(fu), ok)
        assertTrue(codigos(base.copy(acontecimientos = listOf(evento, otro), relaciones = listOf(r))).isEmpty())
        assertTrue("relacion_invalida" in codigos(base.copy(relaciones = listOf(r.copy(haciaId = ev)))))
        assertTrue("relacion_no_aprobada" in codigos(base.copy(acontecimientos = listOf(evento, otro), relaciones = listOf(r.copy(fuenteIds = emptyList())))))
        assertTrue("version_invalida" in codigos(base.copy(versionEsquema = 2)))
    }
}
