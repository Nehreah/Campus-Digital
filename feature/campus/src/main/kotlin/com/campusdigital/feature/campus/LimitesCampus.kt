package com.campusdigital.feature.campus

/** Límites geográficos del plano local del campus. */
data class LimitesCampus(
    val oeste: Double,
    val sur: Double,
    val este: Double,
    val norte: Double,
)
