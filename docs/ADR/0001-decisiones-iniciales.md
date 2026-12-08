# ADR 0001 — Decisiones iniciales del proyecto

- **Fecha:** 8 de diciembre de 2026
- **Estado:** aceptado
- **Fase:** 0.1

## Contexto

El plan v2.0 deja varias decisiones abiertas (sección 12 y 15.6). Antes de
crear la estructura del repositorio hacía falta fijarlas.

## Decisiones

1. **Licencia:** GPL-3.0-or-later. Es copyleft, compatible con las dependencias
   Apache-2.0 del stack y protege el carácter libre del proyecto.
2. **Nombre e identificador:** nombre visible «CampusDigital»; paquete
   `com.campusdigital`. El proyecto es comunitario, no oficial, y el nombre no
   usa la marca institucional.
3. **Inyección de dependencias:** kotlin-inject. Verifica el grafo en tiempo de
   compilación, a costa de algo más de ceremonia.
4. **Idioma:** identificadores, comentarios, KDoc y documentos en español.
   Las rutas de módulos conservan los nombres del plan (`core`, `platform`,
   `feature`) para no divergir de su estructura.
5. **Android mínimo:** API 26 (Android 8.0).
6. **Versiones:** se fijan en `gradle/libs.versions.toml`; nada dinámico.
   Se usa la combinación ya verificada en este equipo: Gradle 9.5.0,
   AGP 9.3.1, Kotlin 2.4.21, KSP 2.3.6 y Compose BOM 2026.09.00.

## Consecuencias

- El código Kotlin usará nombres como `Perfil`, `calcularSemestreActual` o
  `RepositorioPerfil`.
- Cualquier actualización de versión exigirá cambiar el catálogo y volver a
  verificar el build (fase 0.4).
- El nombre y el paquete podrán cambiarse antes de la primera publicación sin
  coste de datos; después implican migración.
