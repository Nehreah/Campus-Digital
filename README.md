# CampusDigital
-
Aplicación móvil **comunitaria** para la Universidad del Valle (sede Meléndez):
perfil estudiantil, historial académico, horario, campus, asuntos estudiantiles
e historia. Funciona **sin conexión** y no envía datos a servidores centrales.

> Proyecto independiente. No es una aplicación oficial de la Universidad del Valle.

## Estado

| Hito | Alcance | Estado |
|------|---------|--------|
| M0 | Fundaciones (repo, build, calidad, reproducibilidad, R8) | completado |
| M1 | Diseño y navegación | completado |
| M2 | Seguridad y persistencia | completado (2.1–2.4) |
| M3 | Perfil | completado (3.1–3.3; 3.4 retirada) |
| M4 | Importador del SIRA | en curso (4.1–4.3 completadas) |
| M5 | Carrera | pendiente |
| M6 | Horario — **primera versión publicable** | pendiente |
| M7–M16 | Compartir, feed, campus, mapa, asuntos, historia, publicación | pendiente |

Avance actual: **19 de 89 microfases** (21,3 % del esfuerzo estimado por tokens).
El detalle de cada entrega está en el [manual de cambios](CHANGELOG.md).

El plan completo vive en `docs/PLAN.html` (v2.1, 89 microfases; basado en el
documento de proyecto v2.0).

## Decisiones fijadas

- **Licencia:** GPL-3.0-or-later (ver `LICENSE`).
- **Nombre:** CampusDigital · paquete `com.campusdigital`.
- **Inyección de dependencias:** kotlin-inject.
- **Sin bloqueo biométrico:** la fase 3.4 se retiró; no se implementará
  biometría ni `FLAG_SECURE` (ver `docs/ADR/0003-sin-bloqueo-biometrico.md`).
- **Idioma:** identificadores, comentarios y documentación en español.
- **Android mínimo:** API 26 (Android 8.0).
- **Compilación:** Gradle 9.5.0 (wrapper con SHA-256), AGP 9.3.1, Kotlin 2.4.21,
  Compose BOM 2026.09.00. Versiones fijadas en `gradle/libs.versions.toml`.

## Compilar

```bash
./gradlew help          # valida wrapper, catálogo y configuración
./gradlew :app:assembleDebug
./gradlew check         # detekt, ktlint, Konsist y pruebas JVM
./gradlew :app:verificarPresupuesto   # límite de tamaño del APK foss
./tools/reproducibilidad/verificar.sh # doble compilación y comparación
```

Requisitos: JDK 21 y Android SDK (API 37, build-tools 36.0.0). La ruta del SDK
se toma de `local.properties` o de la variable `ANDROID_HOME`.

## Estructura

```
app/                 composición, DI, navegación y sabores play/foss
core/                modelo, dominio, datos, base de datos, red, seguridad,
                     sistema de diseño y utilidades comunes
platform/            Bluetooth, ubicación, PDF, notificaciones, actualizaciones,
                     compartir
feature/             perfil, carrera, horario, importador, campus, mapa,
                     asuntos estudiantiles, historia, feed
build-logic/         convenciones de Gradle
content/             datos del campus, historia, horario y plantillas
tools/               feedctl, campus-build, catálogo de escritorio
docs/                arquitectura, ADR, seguridad, privacidad, manual de contenido
```

## Privacidad

Sin analítica, sin SDK de seguimiento y sin servidores propios. Los datos
personales se guardan cifrados en el dispositivo. Ver `docs/SEGURIDAD.md`
(cuando exista) y la política de privacidad antes de publicar.
