package com.campusdigital.core.data.memoria

import com.campusdigital.core.model.memoria.*
import kotlinx.coroutines.runBlocking
import kotlin.test.*

class RepositorioMemoriaTest {
    private class Almacen(var asset: ByteArray = byteArrayOf(1), var cache: ByteArray? = null) : AlmacenCatalogoMemoria {
        var fallaEscritura = false
        override fun leerEmpaquetado() = asset
        override fun leerCache() = cache
        override fun guardarCache(bytes: ByteArray) { check(!fallaEscritura); cache = bytes.copyOf() }
    }
    private fun repo(a: Almacen) = RepositorioMemoria(a, { bytes ->
        require(bytes.size == 1 && bytes[0] > 0)
        CatalogoMemoria(revisionContenido = bytes[0].toInt())
    })
    @Test fun actualizacion() = runBlocking {
        val a = Almacen(byteArrayOf(2), byteArrayOf(1)); val r = repo(a); r.cargar()
        assertEquals(2, (r.estado.value as EstadoCatalogoMemoria.Disponible).catalogo.revisionContenido)
        assertContentEquals(byteArrayOf(2), a.cache)
    }
    @Test fun recuperacion() = runBlocking {
        val r = repo(Almacen(byteArrayOf(0), byteArrayOf(2))); r.cargar()
        assertTrue((r.estado.value as EstadoCatalogoMemoria.Disponible).desdeCache)
    }
    @Test fun noRetroceso() = runBlocking {
        val r = repo(Almacen(byteArrayOf(1), byteArrayOf(3))); r.cargar()
        assertEquals(3, (r.estado.value as EstadoCatalogoMemoria.Disponible).catalogo.revisionContenido)
    }
    @Test fun errorLegible() = runBlocking {
        val r = repo(Almacen(byteArrayOf(0))); r.cargar()
        assertIs<EstadoCatalogoMemoria.Error>(r.estado.value)
    }
    @Test fun escrituraFallida() = runBlocking {
        val a = Almacen(); a.fallaEscritura = true; val r = repo(a); r.cargar()
        assertNotNull((r.estado.value as EstadoCatalogoMemoria.Disponible).aviso)
    }
    @Test fun filtrosYOrden() {
        val aprobado = RevisionMemoria(estado = EstadoEditorial.APROBADO)
        fun evento(id: String, titulo: String, anio: Int?, fin: Int? = null, territorio: TerritorioMemoria = TerritorioMemoria.COLOMBIA) =
            AcontecimientoMemoria(IdMemoria(id), FechaHistorica("Periodo", anio?.let { FechaParcial(it) }, fin?.let { FechaParcial(it) }), territorio, titulo, revision = aprobado)
        val a = evento("a", "Educación pública", 1992, 1994)
        val b = evento("b", "Reforma universitaria", 1918, territorio = TerritorioMemoria.AMERICA_LATINA)
        val c = evento("c", "Educación", null)
        val d = evento("d", "Educación", 2020).copy(revision = RevisionMemoria())
        val catalogo = CatalogoMemoria(acontecimientos = listOf(c, d, a, b))
        assertEquals(listOf(b,a,c), catalogo.buscar())
        assertEquals(listOf(a), catalogo.buscar(FiltroMemoria("EDUCACION PUBLICA", desde=1993, hasta=1993)))
        assertEquals(listOf(b), catalogo.buscar(FiltroMemoria(territorio=TerritorioMemoria.AMERICA_LATINA)))
        assertTrue(catalogo.buscar(FiltroMemoria(concepto=IdMemoria("tema"))).isEmpty())
    }
}
