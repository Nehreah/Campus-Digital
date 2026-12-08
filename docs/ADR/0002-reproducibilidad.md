# ADR 0002 — Compilación reproducible

- **Fecha:** 8 de diciembre de 2026
- **Estado:** aceptado
- **Fase:** 0.4

## Contexto

El plan exige compilación reproducible y ser honesto sobre el límite que impone
Google Play. En esta fase se fijan las dependencias y se comprueba que dos
compilaciones completas producen el mismo APK.

## Decisiones

1. **Bloqueo de dependencias.** `dependencyLocking { lockAllConfigurations() }`
   en el build raíz. Los archivos `gradle.lockfile` de cada módulo se versionan.
   Se regeneran solo con `--write-locks` y revisión manual.
2. **Verificación de artefactos.** `gradle/verification-metadata.xml` con
   sumas SHA-256 de todas las dependencias resueltas (604 componentes en la
   generación inicial). Una dependencia nueva sin suma rompe el build.
3. **Entorno fijo.** `Containerfile` con JDK 21, Android SDK (API 37,
   build-tools 36.0.0) y diffoscope. No contiene claves.
4. **Verificación.** `tools/reproducibilidad/verificar.sh` compila dos veces
   sin caché y compara los APK byte a byte.

## Resultado en esta máquina

Dos compilaciones completas de `:app:assembleDebug` produjeron el mismo
SHA-256 (`d7af0813…`). La comprobación se repite en la integración continua
cuando el calendario lo permita (fase 16.6).

## Límite explícito (Google Play)

Con Play App Signing, Google vuelve a firmar y genera APK por dispositivo a
partir del AAB. Por eso la verificación pública byte a byte se hace sobre el
**APK universal del sabor `foss`**, no sobre el artefacto que distribuye Play.
El AAB de Play sale del mismo código y del mismo entorno; no se promete más.
