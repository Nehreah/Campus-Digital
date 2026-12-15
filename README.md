# CampusDigital
-
Aplicación móvil **comunitaria** para la Universidad del Valle (sede Meléndez):
perfil estudiantil, historial académico, horario, tareas, campus, asuntos
estudiantiles e historia. Funciona **sin conexión** y no envía datos a servidores centrales.

> Proyecto independiente. No es una aplicación oficial de la Universidad del Valle.

## Descargar e instalar

[**Descargar CampusDigital para Android**](docs/CampusDigital-foss-debug.apk)

El APK está en `docs/`, es la variante libre (`foss`) con firma de depuración y
se puede instalar en Android 8.0 o posterior. Es una compilación de prueba para
instalación directa; por ser de depuración ocupa unos 40 MB. La variante de
release queda dentro del presupuesto de 25 MB.

## Estado

| Hito | Alcance | Estado |
|------|---------|--------|
| M0 | Fundaciones (repo, build, calidad, reproducibilidad, R8) | completado |
| M1 | Diseño y navegación | completado |
| M2 | Seguridad y persistencia | completado (2.1–2.4) |
| M3 | Perfil | completado (3.1–3.3; 3.4 retirada) |
| M4 | Importador del SIRA | completado (4.1–4.9) |
| M5 | Carrera (pensum y métricas) | completado (5.1–5.4) |
| M6 | Horario y Tareas (6.1–6.14) — **primera versión publicable** | completado (6.1–6.14) |
| M7 | Publicación temprana | pospuesta para después de M16 (documentación preparada) |
| M8 | Compartir (8.1–8.5) | completado (8.1–8.5) |
| M9 | Feed firmado (9.1–9.7) | completado (9.1–9.7) |
| M10 | Actualizaciones (10.1–10.2) | completado (10.1–10.2) |
| M11 | Campus: datos (11.1–11.6) | en curso (11.1–11.2 completadas) |
| M12–M16 | Campus pantallas, mapa, asuntos (con objetos perdidos), historia y publicación final | pendiente |

Avance actual: **59 de 98 microfases** (58,6 % del esfuerzo estimado por tokens).
La siguiente microfase es la 11.3 (tubería de imágenes WebP del campus). La publicación
temprana (M7) se hará al final, después de M16.
El detalle de cada entrega está en el [manual de cambios](CHANGELOG.md).

El plan completo vive en `docs/PLAN.html` (v2.4, 98 microfases; basado en el
documento de proyecto v2.0). La v2.2 rediseñó «Tareas» (de 2 a 9 fases, ahora en
M6), la v2.3 fijó sus decisiones y la v2.4 incorporó «Objetos perdidos» en M14
(fases 14.9–14.10).

## Importar el tabulado del SIRA

Después de crear tu perfil, toca **Importar datos** y selecciona el tabulado
en PDF. Revisa tu nombre y las asignaturas por periodo. Puedes corregir
nombres, créditos y notas antes de confirmar. El perfil y el historial se
guardan juntos en el dispositivo; el PDF se lee sin crear una copia local.

En **Carrera → Pensum** puedes recorrer los periodos importados, empezando por
el último. Cada periodo muestra sus créditos, promedio ponderado y estímulo
si lo hubo. Las asignaturas canceladas se distinguen en la lista y no afectan
el promedio.

En **Carrera → Métricas** puedes consultar el promedio acumulado, los créditos,
los estímulos y la evolución por periodo. Los periodos sin notas aparecen como
«Sin calificar».

## Actualizar el horario incluido

Reemplaza [`tools/schedule-build/datos/Horarios_SIRA.json`](tools/schedule-build/datos/Horarios_SIRA.json)
con la exportación plana del SIRA de un solo periodo. `./gradlew :app:generarHorario`
valida los bloques, muestra el recuento y genera la tabla normalizada y el
manifiesto SHA-256 en `app/build/generated/assets/horario/horarios/<periodo>/`.
Los APK incluyen ese paquete automáticamente.

El dominio une cada asignatura matriculada con su horario por periodo, código y
grupo, tolera el sufijo M/C del SIRA y detecta los choques de hora. Las materias
que no aparecen en el JSON se informan aparte de las que solo tienen «sin
horario fijo».

En **Carrera → Pensum**, cada periodo tiene un módulo **Horario** desplegable.
Muestra columnas por día con desplazamiento horizontal y cápsulas en orden de
hora; los choques se resaltan. Las prácticas de día completo y los bloques sin
espacio llevan su propia etiqueta. Si una asignatura no trae horario fijo o no
aparece en la fuente, su tarjeta permite **agregar un bloque manual** (guardado
cifrado en el dispositivo y marcado como «Manual»). **Ir al edificio** abre
Campus con el código elegido. Si el periodo no tiene paquete incluido, se
mantiene el aviso con el enlace al SIRA.

En **Carrera**, el botón **Tareas** abre el semestre actual: muestra las
materias matriculadas (sin contar las canceladas), las tareas activas y la
próxima clase de cada asignatura. Al tocar una materia se abre su información,
su horario con «Ir al edificio» y sus tareas activas y entregadas (fase 6.10).
El detalle de una tarea permite crearla o editarla, elegir compañeros y
adjuntar PDF, imágenes y enlaces (fases 6.11 y 6.12).

## Tareas (plan v2.3)

El botón «Tareas» de Carrera queda ligado al **semestre actual** y al **horario**
(fases 6.6 a 6.14, después de la pantalla de horario 6.4–6.5). El dominio de la
fase 6.6 ya modela tareas, compañeros, anexos, estados y conteos. La fase 6.7
guarda las tareas, los compañeros y los metadatos de anexos en SQLCipher. La
fase 6.8 añade la copia cifrada de PDF e imágenes (selector SAF, 10 MB por
archivo y 100 MB en total), los enlaces `https` y la apertura con permiso
temporal. La fase 6.9 abre desde Carrera la pantalla del semestre con periodo,
semestre, indicadores de materias y tareas activas, y una lista de asignaturas
con su próxima clase. La fase 6.10 abre la asignatura con su información,
bloques de horario, «Ir al edificio» y las tareas agrupadas en activas y
entregadas. La fase 6.11 añade el detalle y la edición de tareas, con compañeros
elegidos desde el selector de contactos del sistema. La fase 6.12 suma los
anexos: PDF, imágenes y enlaces con su dominio visible antes de abrir. La fase
6.13 agrega recordatorios locales (alarma inexacta, sin permiso de alarmas
exactas) y la 6.14 cierra el módulo con el **Archivo de tareas** en solo lectura:
allí quedan las tareas de semestres anteriores, las archivadas y las de materias
canceladas o ausentes. Antes de archivar una tarea de un semestre anterior se
pueden abrir o guardar sus PDF; solo esos PDF se eliminan tras confirmar.
En enero y julio se conserva el semestre anterior.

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
- **Anexos:** elige PDF e imágenes con el selector del sistema; las copias se
  cifran al guardar la tarea (10 MB por archivo y 100 MB en total). Los enlaces
  `https` muestran su dominio antes de abrirse y quitar un anexo guardado pide
  confirmación.
- **Recordatorios:** entrega por defecto a las 23:59 (America/Bogota) y aviso
  1 día antes. Puedes elegir 3 horas antes, una fecha y hora propias o ningún
  aviso. Android puede demorar la notificación, sobre todo en reposo.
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
personales (incluidas las tareas y sus anexos) se guardan cifrados en el
dispositivo. La app no declara el permiso de Internet. El sitio público está en
[`docs/index.html`](docs/index.html): presenta la app y enlaza la
[política de privacidad](docs/privacidad.html) y los
[términos de uso (EULA)](docs/eula.html). La política se abre también desde
**Perfil**.

La preparación de la ficha de Play y de las pruebas cerradas está en
[`docs/publicacion/`](docs/publicacion/README.md).
