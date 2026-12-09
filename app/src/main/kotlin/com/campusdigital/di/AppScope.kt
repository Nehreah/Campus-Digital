package com.campusdigital.di

import me.tatarka.inject.annotations.Scope

/** Alcance de los objetos que viven mientras la app está en memoria. */
@Scope
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY_GETTER)
annotation class AppScope
