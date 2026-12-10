# CampusDigital
-
Aplicación móvil **comunitaria** para la Universidad del Valle (sede Meléndez):
perfil estudiantil, historial académico, horario, tareas, campus, asuntos
estudiantiles e historia. Funciona **sin conexión** y no envía datos a servidores centrales.

> Proyecto independiente. No es una aplicación oficial de la Universidad del Valle.

## Estado

| Hito | Alcance | Estado |
|------|---------|--------|
| M0 | Fundaciones (repo, build, calidad, reproducibilidad, R8) | completado |
| M1 | Diseño y navegación | completado |
| M2 | Seguridad y persistencia | completado (2.1–2.4) |
| M3 | Perfil | completado (3.1–3.3; 3.4 retirada) |
| M4 | Importador del SIRA | en curso (4.1–4.8 completadas; 4.9 en desarrollo) |
| M5 | Carrera (pensum y métricas) | pendiente |
| M6 | Horario y Tareas (6.1–6.14) — **primera versión publicable** | pendiente |
| M7–M16 | Compartir, feed, campus, mapa, asuntos, historia, publicación | pendiente |

Avance actual: **24 de 96 microfases** (24,1 % del esfuerzo estimado por tokens).
El detalle de cada entrega está en el [manual de cambios](CHANGELOG.md).

El plan completo vive en `docs/PLAN.html` (v2.3, 96 microfases; basado en el
documento de proyecto v2.0). La v2.2 rediseñó «Tareas» (de 2 a 9 fases, ahora en
M6) y la v2.3 fijó sus decisiones.

## Tareas (plan v2.3)

El botón «Tareas» de Carrera queda ligado al **semestre actual** y al **horario**
(fases 6.6 a 6.14, después del emparejamiento de horario 6.3):

1. **Tareas del semestre:** materias matriculadas (sin canceladas), tareas
   activas y un módulo con scroll con una tarjeta por asignatura (próximo
   vencimiento y próxima clase).
2. **Asignatura:** información, bloques de horario con «Ir al edificio» y sus
   tareas.
3. **Tarea:** descripción, fecha y hora de entrega, prioridad, estado, tipo,
   peso y nota (informativos, no alteran el promedio del SIRA), recordatorio
   local, compañeros y anexos.

Decisiones fijadas para Tareas:

- **Compañeros:** escritos a mano o elegidos de los contactos con el selector del
  sistema (sin permiso de lectura de contactos).
- **Anexos:** PDF, imágenes y enlaces `https`; 10 MB por archivo y 100 MB en
  total; se guardan cifrados en el almacenamiento privado.
- **Valores por defecto:** entrega a las 23:59 (America/Bogota) y recordatorio
  1 día antes.
- **Semestres anteriores:** tareas en solo lectura; sus PDF se eliminan al
  archivar (con aviso y confirmación).
- **Privacidad:** compañeros, descripciones y anexos no se comparten por
  Bluetooth ni aparecen en la tarjeta estudiantil; entran solo en el respaldo
  cifrado (16.1).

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
platform/            Bluetooth, ubicación, PDF, archivos, contactos,
                     notificaciones, actualizaciones, compartir
feature/             perfil, carrera, tareas, horario, importador, campus, mapa,
                     asuntos estudiantiles, historia, feed
build-logic/         convenciones de Gradle
content/             datos del campus, historia, horario y plantillas
tools/               feedctl, campus-build, catálogo de escritorio
docs/                arquitectura, ADR, seguridad, privacidad, manual de contenido
```

## Privacidad

Sin analítica, sin SDK de seguimiento y sin servidores propios. Los datos
personales (incluidas las tareas y sus anexos) se guardan cifrados en el dispositivo. Ver `docs/SEGURIDAD.md`
(cuando exista) y la política de privacidad antes de publicar.
