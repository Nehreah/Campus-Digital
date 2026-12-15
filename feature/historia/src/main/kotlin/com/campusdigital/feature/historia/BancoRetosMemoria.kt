package com.campusdigital.feature.historia

import com.campusdigital.core.domain.memoria.BancoEducativo
import com.campusdigital.core.domain.memoria.MotorEducativoMemoria
import com.campusdigital.core.domain.memoria.SesionEducativa
import com.campusdigital.core.model.memoria.CatalogoMemoria

/** No incorporar preguntas sintéticas ni borradores sin aprobación editorial explícita. */
private val bancoPublicoMemoria = BancoEducativo(revision = 1, preguntas = emptyList())

/** Punto de entrada offline para los retos de las siguientes microfases. */
fun iniciarRetoMemoria(catalogo: CatalogoMemoria, semilla: Long, cantidad: Int = 10): SesionEducativa =
    MotorEducativoMemoria.iniciar(catalogo, bancoPublicoMemoria, semilla, cantidad)
