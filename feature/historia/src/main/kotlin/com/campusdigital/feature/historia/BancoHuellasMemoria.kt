package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.FechaRevisadaHuellas
import com.campusdigital.core.domain.memoria.MotorHuellasDelTiempo
import com.campusdigital.core.domain.memoria.SesionHuellas
import com.campusdigital.core.model.memoria.CatalogoMemoria

/** Solo entradas con revisión específica de la fecha y su evidencia. No publicar fixtures. */
private val bancoFechasPublico: List<FechaRevisadaHuellas> = emptyList()
fun iniciarHuellasMemoria(catalogo: CatalogoMemoria, semilla: Long): SesionHuellas =
    MotorHuellasDelTiempo.iniciar(catalogo, bancoFechasPublico + BancoTemporalMemoria.fechas(catalogo), semilla)
