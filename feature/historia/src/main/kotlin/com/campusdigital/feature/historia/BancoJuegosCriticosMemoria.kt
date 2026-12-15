package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.CatalogoMemoria

/** Solo fichas revisadas; no publicar los fixtures sintéticos. */
private val clasificacionesPublicas: List<FichaJuegoII.Clasificar> = emptyList()
private val fuentesPublicas: List<FichaJuegoII.Fuentes> = emptyList()
private val anatomiaPublica: List<FichaJuegoII.Anatomia> = emptyList()
fun iniciarJuegoCriticoMemoria(c: CatalogoMemoria, modo: JuegoMemoriaII, semilla: Long): SesionJuegoII =
    MotorJuegosCriticosMemoria.iniciar(c, modo, 1, when (modo) {
        JuegoMemoriaII.CLASIFICAR -> clasificacionesPublicas + BancoTemporalMemoria.clasificar(c)
        JuegoMemoriaII.FUENTES -> fuentesPublicas
        JuegoMemoriaII.ANATOMIA -> anatomiaPublica
    }, semilla)
