package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.*
import com.campusdigital.core.model.memoria.CatalogoMemoria

/** Solo fichas revisadas; las pruebas sintéticas viven fuera de los assets. */
private val fragmentosPublicos: List<FichaJuegoI.Fragmento> = emptyList()
private val epocasPublicas: List<FichaJuegoI.Epoca> = emptyList()
private val paralelasPublicas: List<FichaJuegoI.Paralela> = emptyList()
fun iniciarJuegoAdicionalMemoria(c: CatalogoMemoria, modo: JuegoMemoriaI, semilla: Long): SesionJuegoI =
    MotorJuegosAdicionalesMemoria.iniciar(c, modo, 1, when (modo) {
        JuegoMemoriaI.FRAGMENTOS -> fragmentosPublicos
        JuegoMemoriaI.EPOCA -> epocasPublicas + BancoTemporalMemoria.epocas(c)
        JuegoMemoriaI.PARALELAS -> paralelasPublicas
    }, semilla)
