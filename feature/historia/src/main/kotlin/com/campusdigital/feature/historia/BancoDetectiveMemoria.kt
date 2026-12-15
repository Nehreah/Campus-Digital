package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.ExpedienteDetective
import com.campusdigital.core.domain.memoria.MotorDetectiveDeArchivo
import com.campusdigital.core.domain.memoria.SesionEducativa
import com.campusdigital.core.model.memoria.CatalogoMemoria

/** No publicar expedientes sintéticos ni textos retenidos. */
private val expedientesPublicos: List<ExpedienteDetective> = emptyList()
fun iniciarDetectiveMemoria(catalogo: CatalogoMemoria, semilla: Long): SesionEducativa =
    MotorDetectiveDeArchivo.iniciar(catalogo, 1, expedientesPublicos + BancoTemporalMemoria.detective(catalogo), semilla)
