package com.campusdigital.core.database.memoria

import com.campusdigital.core.database.CampusDigitalBase
import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.IdMemoria
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RepositorioProgresoSql(private val abrir: () -> CampusDigitalBase) : RepositorioProgresoMemoria {
    private fun clave(id: String, tipo: String) = ClaveContenidoMemoria(IdMemoria(id), TipoContenidoMemoria.valueOf(tipo))
    override suspend fun obtener(): ProgresoMemoria = withContext(Dispatchers.IO) {
        val base = abrir(); val q = base.progresoMemoriaQueries
        base.transactionWithResult {
            ProgresoMemoria(
                q.obtenerExploraciones().executeAsList().map { ExploracionMemoria(clave(it.contenido_id, it.tipo), it.primera_vez, it.ultima_vez) },
                q.obtenerMarcadores().executeAsList().map { MarcadorMemoria(clave(it.contenido_id, it.tipo), it.creado) },
                q.obtenerIntentos().executeAsList().map { IntentoMemoria(IdMemoria(it.intento_id), IdMemoria(it.actividad_id), it.realizado, it.aciertos.toInt(), it.total.toInt()) },
                q.obtenerSellos().executeAsList().map { SelloMemoria(IdMemoria(it.sello_id), it.obtenido) },
            )
        }
    }
    override suspend fun explorar(contenido: ClaveContenidoMemoria, instante: Long) = withContext(Dispatchers.IO) {
        validarInstanteMemoria(instante)
        val base = abrir(); val q = base.progresoMemoriaQueries
        base.transaction {
            q.insertarExploracion(contenido.id.valor, contenido.tipo.name, instante, instante)
            q.actualizarPrimera(instante = instante, contenido = contenido.id.valor, clase = contenido.tipo.name)
            q.actualizarUltima(instante = instante, contenido = contenido.id.valor, clase = contenido.tipo.name)
        }
    }
    override suspend fun marcar(contenido: ClaveContenidoMemoria, activo: Boolean, instante: Long): Unit = withContext(Dispatchers.IO) {
        validarInstanteMemoria(instante)
        val q = abrir().progresoMemoriaQueries
        if (activo) q.insertarMarcador(contenido.id.valor, contenido.tipo.name, instante)
        else q.quitarMarcador(contenido.id.valor, contenido.tipo.name)
    }
    override suspend fun registrar(intento: IntentoMemoria) = withContext(Dispatchers.IO) {
        val base = abrir(); val q = base.progresoMemoriaQueries
        base.transaction {
            q.insertarIntento(intento.id.valor, intento.actividad.valor, intento.realizado, intento.aciertos.toLong(), intento.total.toLong())
            val guardado = q.obtenerIntento(intento.id.valor).executeAsOne()
            require(guardado.actividad_id == intento.actividad.valor && guardado.realizado == intento.realizado &&
                guardado.aciertos == intento.aciertos.toLong() && guardado.total == intento.total.toLong()) { "ID de intento en conflicto" }
        }
    }
    override suspend fun otorgar(sello: SelloMemoria): Unit = withContext(Dispatchers.IO) {
        abrir().progresoMemoriaQueries.insertarSello(sello.id.valor, sello.obtenido)
    }
    override suspend fun borrar() = withContext(Dispatchers.IO) {
        val base = abrir(); val q = base.progresoMemoriaQueries
        base.transaction {
            q.borrarSellos(); q.borrarIntentos(); q.borrarMarcadores(); q.borrarExploraciones()
        }
    }
}
