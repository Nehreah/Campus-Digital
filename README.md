# CampusDigital
-
Aplicación móvil **comunitaria** para la Universidad del Valle (sede Meléndez):
perfil estudiantil, historial académico, horario, tareas, campus, asuntos
estudiantiles y Memoria (intervención parcial completada, acreditación pendiente). El objetivo es funcionar **sin conexión** para las funciones locales; la validación integral y de privacidad está pendiente.

> Proyecto independiente. No es una aplicación oficial de la Universidad del Valle.

## Arquitectura local-first (requisito transversal)

La interfaz debe leer del almacenamiento persistente local. Noticias y horario deben conservar la última versión válida incluso al cerrar la aplicación o reiniciar el dispositivo. La conexión se utiliza para actualizar datos públicos en segundo plano, sin bloquear consultas, y para operaciones inherentemente remotas. Una descarga fallida o inválida no elimina ni sustituye datos locales. Las modificaciones privadas permanecen en el dispositivo. Véase [ADR 0005](docs/ADR/0005-local-first.md) para el contrato y las pruebas de aceptación pendientes.

El horario incluido se seguirá generando durante la compilación como paquete inicial; se añade el requisito de actualización de paquetes por periodo sin reinstalar el APK. La consulta local, la instalación atómica y la actualización manual independiente están implementadas en el acumulado 06; falta configurar el origen editorial real y verificar Android.

## Descargar e instalar

- **Página del proyecto:** [nehreah.github.io/Campus-Digital](https://nehreah.github.io/Campus-Digital/)
- **Estado de Campus y compilación:** [Acumulado 09: local-first y recuperación](docs/campus/ACUMULADO_09.md) · [Acumulado 08: prácticas locales de Memoria](docs/campus/ACUMULADO_08.md) · [Acumulado 07: navegación peatonal vectorial local](docs/campus/ACUMULADO_07.md) · [Acumulado 06: noticias y horarios independientes](docs/campus/ACUMULADO_06.md). No hay nueva APK verificada.

El APK histórico (excluido de los acumulados de código) correspondía a la variante libre (`foss`) con firma de depuración (`:app:assembleFossDebug`, ~89 MB) y se puede instalar en Android 8.0 o posterior. Es una compilación de prueba para instalación directa; el presupuesto de release FOSS (25 MiB) y la compilación release firmada siguen pendientes según el [acta 16.6](docs/release/CIERRE_GLOBAL_16_6.md).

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
| M7 | Publicación diferida (ID histórico) | pospuesta hasta cerrar M17 y 16.3–16.5 (documentación preparada) |
| M8 | Compartir (8.1–8.5) | completado (8.1–8.5) |
| M9 | Feed firmado (9.1–9.7) | completado (9.1–9.7) |
| M10 | Actualizaciones (10.1–10.2) | completado (10.1–10.2) |
| M11 | Campus: datos (11.1–11.6) | en curso (11.1–11.2 completadas) |
| M12–M14 | Campus pantallas, mapa, asuntos (con objetos perdidos) | 12.1–14.10 implementadas parcialmente; validación integral pendiente |
| M16.1–16.2 | Respaldo y seguridad base | implementadas parcialmente |
| M17 | Memoria — último módulo funcional (32 microfases; sustituye M15) | 32/32 intervenidas; acreditación integral pendiente |
| M16.3–16.5 | R8, rendimiento, accesibilidad y SBOM | 16.3–16.5 intervenidas parcialmente |
| 7.1 y 16.6 | Preparación y auditoría final | intervenidas; publicación y acreditación pendientes |

Avance: **121 de 121 microfases intervenidas; 59 de 121 acreditadas históricamente** (48,8 % por cantidad; 46,6 % del esfuerzo estimado por tokens).
Las microfases 11.3 (WebP), 11.4 (SQLite/FTS4) y 11.5 (editor local) y 11.6 (inventario de licencias) tienen código actualizado y validación parcial; siguen pendientes de verificación integral. El [editor del catálogo](tools/catalogo-editor/catalogo.html) exporta correcciones por código; véase su [manual](tools/catalogo-editor/README.md). El [inventario de licencias](docs/campus/LICENCIAS.md) documenta la atribución por foto y exige revisión documental de permisos antes de publicar. La base pública precargada se distribuye junto con su SHA-256, independiente de la base privada SQLCipher. La publicación
temprana (M7) y 16.6 se harán después de M17 y 16.3–16.5. El M15 anterior se retira sin renumerar entregas existentes.
La microfase 12.1 conecta la pantalla Campus al catálogo local, con tarjetas, zonas A–E, categorías y ocultación de proyectados por defecto. Seis pruebas aisladas de lógica aprobadas; falta compilar y probar en Android con el catálogo real. La 12.2 incorpora la ficha de edificio, galería WebP local con atribución y fuentes, retorno al listado y aviso «Información referencial». Cinco pruebas Kotlin aisladas y una consulta SQLite sintética aprobadas; pendiente validar Compose y fotos reales. La 12.3 conecta el buscador FTS4 local con texto, zonas, categorías y estado, prefijos, normalización de tildes y espera de 250 ms. Seis comprobaciones Kotlin aisladas y cinco consultas SQLite sintéticas aprobadas; pendiente Gradle, Compose, TalkBack y catálogo real regenerado. La 13.1 añade la pestaña Mapa con estilo MapLibre vectorial local, comprobación de PMTiles v3 y SHA-256, controles de cámara y tratamiento de paquetes ausentes. Seis comprobaciones Kotlin y seis Python sintéticas aprobadas. Pendientes cartografía real, regeneración de locks, compilación Android, modo avión y medición del APK. Véase [manual de mapa offline](docs/campus/MAPA_OFFLINE.md). La 13.2 añade marcadores por categoría, agrupación adaptativa por zoom, resúmenes enlazados a las fichas y soporte de polígonos A–E documentados. Cinco pruebas aisladas Kotlin aprobadas; pendientes Gradle, Android y cartografía real. La 13.3 incorpora ubicación puntual bajo permiso explícito, validación de precisión y cobertura, cancelación al abandonar el mapa y marcador temporal sin persistencia. Cinco pruebas aisladas Kotlin aprobadas; faltan Gradle, fusión de manifiestos, locks y pruebas en Android. La 13.4 incorpora un generador local OSM JSON → GeoJSON con conectividad dirigida, correcciones documentadas y diez pruebas Python sintéticas superadas. Falta el extracto real y su revisión; véase [contrato del grafo](content/campus/geo/README.md). La 13.5 añade A* portable en :core:domain con lector GeoJSON v1, pesos en milímetros y rutas dirigidas, cancelables y reproducibles. Siete pruebas Kotlin aisladas (3.456 pares comparados con Floyd–Warshall) y cuatro comprobaciones del lector con adaptador temporal para serialización antigua; quedan Gradle, pruebas con dependencias oficiales y pares de edificios reales. La 13.6 conecta A* con el mapa, fichas y accesos documentados vinculados al SHA-256 del grafo. Permite origen manual, sugerencia de entrada fuera de cobertura (distancia recta, no ruta externa), distancia por senderos y cancelación. Cinco pruebas Kotlin aisladas aprobadas. Pendientes locks regenerados, Android y datos reales. La 14.1 incorpora la portada de Asuntos y la navegación interna de Autosuficiencia (Asamblea, Consejos, Representantes y Organizaciones). Denuncias y Consejería se identifican como no operativas, sin captura de datos. Cinco comprobaciones Kotlin aisladas con aserciones temporales aprobadas; pendientes compilación Compose, pruebas instrumentadas y revisión de textos. La 14.2 incorpora La Asamblea con cuatro fichas desplegables y siete entradas orientativas de mociones configurables en `CatalogoAsamblea.kt`, con fuentes de Univalle, Robert’s Rules y UT Dallas. No sustituye los reglamentos locales; requiere aprobación editorial. Nueve pruebas Kotlin aisladas (cuatro nuevas y cinco de regresión) aprobadas, pendientes Gradle y Android. La 14.3 añade el temporizador de moderación con reloj monotónico, perfiles de 1/2/3/5 minutos, pausa, reanudación, extensión de 30 segundos y cola FIFO numerada sin nombres. Seis pruebas Kotlin aisladas aprobadas; pendientes Gradle, Compose, rotación y reloj real. Al salir de La Asamblea se descarta la sesión; sin alarma ni servicio de fondo. La 14.4 integra AlarmManager con setAlarmClock bajo permiso y aviso aproximado alternativo, notificación con sonido y vibración sujetos a ajustes del sistema, y pantalla encendida opcional. Siete pruebas de política y seis de regresión aisladas aprobadas; pendientes Gradle y pruebas de bloqueo, permisos, sonido y Doze en Android. Siguiente desarrollo: 14.5 (plantilla de relatoría).
El detalle de cada entrega está en el [manual de cambios](CHANGELOG.md).

El plan completo vive en [`docs/PLAN.html`](docs/PLAN.html) (v2.5, 121 microfases; basado en el
documento de proyecto v2.0). La v2.2 rediseñó «Tareas» (de 2 a 9 fases, ahora en
M6), la v2.3 fijó sus decisiones y la v2.4 incorporó «Objetos perdidos» en M14
(fases 14.9–14.10). La v2.5 sustituye M15 por M17 Memoria y adopta navegación horizontal en el plan. El código y el APK no cambian. Véase [ADR 0004](docs/ADR/0004-memoria-ultimo-modulo.md).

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
dispositivo. El acceso a Internet se limita al contenido público y a las funciones de actualización previstas; el manifiesto fusionado y el tráfico real quedan pendientes de auditoría (véase SECURITY.md). El sitio público está en [nehreah.github.io/Campus-Digital](https://nehreah.github.io/Campus-Digital/) ([`docs/index.html`](docs/index.html)): presenta la app, ofrece la descarga directa del APK y enlaza la
[política de privacidad (borrador)](docs/privacidad.html). El EULA y la integración de la política en **Perfil** deben comprobarse en el proyecto base.

La preparación de la ficha de Play y de las pruebas cerradas está en
[`docs/publicacion/`](docs/publicacion/README.md).


La microfase 14.5 incorpora dos plantillas DOCX y descarga local del formato en blanco desde La Asamblea mediante SAF. Renderizado revisado en LibreOffice; pendiente Gradle, Android y Microsoft Word. La 14.6 añade formulario temporal, filas repetibles, validación y exportación Word editable por SAF desde la plantilla interna. Ocho grupos de comprobaciones aisladas y renderizado de ejemplo en LibreOffice aprobados. Pendiente Gradle, Android y Microsoft Word. La 14.7 incorpora fichas diferenciadas de consejos estudiantiles y representaciones ante órganos institucionales, con siete fuentes oficiales consultadas el 14 de diciembre de 2026. No contiene titulares ni contactos personales. Cuatro pruebas aisladas nuevas y cinco de navegación aprobadas; pendientes Gradle, Compose y revisión editorial. La 14.8 añade seis fichas sobre organizaciones estudiantiles con cinco fuentes institucionales, sin contactos personales ni directorio de integrantes. Once pruebas aisladas de catálogo y navegación aprobadas; pendientes Gradle, Android y revisión editorial. La 14.9 incorpora el dominio de objetos perdidos, catálogo JSON Ed25519, caché offline con verificación de todas las imágenes y CLI `feedctl objetos`. Seis grupos de pruebas Kotlin/JVM aisladas aprobados con adaptador temporal de serialización; pendiente Gradle, Tink, servidor y claves reales. Contrato y publicación: [`content/objetos/README.md`](content/objetos/README.md). La 14.10 añade pantalla de objetos perdidos con caché firmada, filtros, búsqueda, paginación y correo externo confirmado. Seis pruebas aisladas de lógica aprobadas; pendiente Gradle, Android y configuración de producción. Véase `app/src/main/assets/objetos/config.properties` y la guía del catálogo. La 16.1 añade copias lógicas cifradas de diez tablas privadas mediante SAF y restauración confirmada, sin exportar claves ni preferencias DataStore independientes. Diez pruebas criptográficas aisladas y comprobaciones de códec y esquema aprobadas; pendientes Gradle, JDBC y Android. Véase [respaldo cifrado](docs/seguridad/RESPALDO.md). La 16.2 añade [SECURITY.md](SECURITY.md), reglas de exclusión de respaldo, política TLS, control de anexos y auditoría estática en CI. Nueve pruebas Python y tres comprobaciones Kotlin aisladas aprobadas; pendientes manifiestos fusionados, Gradle y Android. Por decisión del propietario, se adelanta M17 y se difieren 16.3–16.5 al cierre. La 17.01 registra una auditoría de entrada con hashes, cinco rutas y el inventario del atlas. Seis pruebas nuevas Python, nueve de seguridad, diez del grafo y suite del editor aprobadas; Gradle bloqueado por DNS, APK release y datos reales pendientes. Véase [acta 17.01](docs/memoria/ACTA_17_01.md). La 17.02 añade [sistema visual de Memoria](docs/memoria/SISTEMA_VISUAL_17_02.md) aislado en designsystem, seis componentes, nueve estados y cuatro previews. Seis pruebas estáticas de tokens aprobadas; fuentes originales, compilación Compose y pruebas visuales pendientes. La 17.03 añade [Zorrito Cañero editorial](docs/memoria/ZORRITO_EDITORIAL_17_03.md): seis poses, cinco bustos, silueta, hoja maestra, SVG/VectorDrawable/WebP y manifiesto de licencia/hashes. Siete pruebas de recursos aprobadas; aprobación artística y Android pendientes. La 17.04 añade [Zorrito Cañero pixel art](docs/memoria/ZORRITO_PIXEL_17_04.md): 20 PNG originales, cuatro hojas nodpi y Canvas de escala entera con movimiento reducido. Siete pruebas estáticas y cuatro ciclos Kotlin con seis casos de escala aprobados; Android y aprobación artística pendientes. La 17.05 añade [esquema canónico de Memoria](docs/memoria/ESQUEMA_CANONICO_17_05.md), modelos Kotlin común y validación de identidad, fechas, referencias, evidencias y estados editoriales. Doce grupos JVM aislados aprobados; pendientes Gradle, serialización y extracción. La 17.06 añade el [extractor reproducible del atlas](docs/memoria/EXTRACTOR_ATLAS_17_06.md): 50 acontecimientos, 45 referencias, 14 fichas, 100 afirmaciones y 86 asociaciones pendientes; diez pruebas Python nuevas aprobadas. Datos editoriales fuera del APK, pendientes de revisión y serialización. La 17.07 incorpora [revisión local I](docs/memoria/REVISION_LOCAL_17_07.md): cuatro hechos revisados provisionalmente, cuatro interpretaciones retenidas, siete fuentes normalizadas y siete respaldos localizados; ocho pruebas Python nuevas y validador Kotlin aislado aprobados. Catálogo editorial no publicable. La 17.08 incorpora [revisión local II](docs/memoria/REVISION_LOCAL_17_08.md): nueve hitos restantes, ocho hechos aprobados provisionalmente, uno retenido por fecha y nueve interpretaciones retenidas; diez pruebas Python nuevas y validador Kotlin aislado aprobados. Catálogo no publicable. La 17.09 incorpora [revisión Colombia I](docs/memoria/REVISION_COLOMBIA_17_09.md): siete hitos nacionales, seis hechos aprobados provisionalmente, uno retenido y siete interpretaciones retenidas. Nueve pruebas Python nuevas y validador Kotlin aislado aprobados; catálogo no publicable. La 17.10 incorpora [revisión Colombia II](docs/memoria/REVISION_COLOMBIA_17_10.md): ocho hitos restantes, ocho hechos acotados y ocho interpretaciones retenidas; diez pruebas Python nuevas y validador Kotlin aislado aprobados. Catálogo no publicable. La 17.11 incorpora [revisión América Latina I](docs/memoria/REVISION_LATAM_17_11.md): siete hechos y siete interpretaciones retenidas, 80 pruebas Python y validador Kotlin aprobados; añade una lectura editorial independiente sobre financiación de la Ley 30, pendiente de revisión e integración. La 17.12 incorpora [revisión América Latina II](docs/memoria/REVISION_LATAM_17_12.md): quince hechos acotados, quince interpretaciones retenidas y auditoría preliminar de las catorce fichas. 89 pruebas Python y validador Kotlin aislado aprobados; 137 incidencias de publicación. La 17.13 incorpora [marco del manuscrito](docs/memoria/MARCO_MANUSCRITO_17_13.md): cinco dimensiones, narrativa transversal, seis rutas, 18 vínculos y cinco síntesis retenidas; sin testimonios ni datos personales, 100 pruebas Python y validador Kotlin/JVM aprobados (162 incidencias de publicación). Autorización y revisión editorial pendientes. 

Ampliación 17.13: cuatro ejes de Problemáticas (fragmentación, caudillismo, relevo generacional y paternalismo), con contraste documental y reflexión. Caudillismo ampliado con reconocimiento personal, participación selectiva y trabajo invisible. Hipótesis diferenciadas de hallazgos y retenidas; ver `docs/memoria/MARCO_MANUSCRITO_17_13.md`. 

La 17.14 añade [pipeline multimedia](docs/memoria/PIPELINE_MULTIMEDIA_17_14.md): inventario de siete apariciones y tres recursos históricos retenidos, ZIP reproducible de revisión con 15 recursos del Zorrito, límites, hashes y WebP. 11 pruebas nuevas, 120 acumuladas; derechos, fotos reales, aprobación artística y Gradle pendientes. 

La 17.15 añade [catálogo público offline](docs/memoria/CATALOGO_OFFLINE_17_15.md): autorización individual con SHA-256, asset inicial vacío, lector JSON, Flow, recuperación privada y filtros. 10 pruebas Python nuevas (130 acumuladas) y 6 grupos Kotlin aislados con decodificador inyectado aprobados. Pendientes serialización real, Android y autorización editorial. 

La 17.16 añade [progreso privado](docs/memoria/PROGRESO_PRIVADO_17_16.md): cuatro tablas, migración 7→8, favoritos y exploración explícitos, intentos y sellos idempotentes, borrado y extensión del respaldo cifrado. Ocho pruebas SQLite/Python nuevas (138 acumuladas) y ocho comprobaciones Kotlin aisladas aprobadas; Gradle, JDBC, SQLCipher y Android pendientes.


La 17.17 añade [navegación de Memoria](docs/memoria/NAVEGACION_17_17.md): etiqueta Memoria, grafo anidado `historia`, índice con ocho accesos, selección por jerarquía y conservación declarativa del estado. Atlas conserva la consulta offline y Pasaporte el progreso; seis destinos muestran preparación. Ocho pruebas Python nuevas (146 acumuladas) y seis comprobaciones Kotlin aisladas aprobadas; tres pruebas instrumentadas escritas, pendientes de Gradle y dispositivo. No se añaden enlaces externos.


La 17.18 añade [inicio y territorios](docs/memoria/INICIO_17_18.md): portada editorial, Zorrito, búsqueda de acontecimientos, selección de los tres territorios, continuación del último acontecimiento autorizado y accesos secundarios. 8 pruebas estáticas nuevas (154 acumuladas) y 10 comprobaciones Kotlin aisladas aprobadas; Android y dos pruebas instrumentadas nuevas pendientes. Catálogo público aún vacío. Siguiente desarrollo: 17.19, cronología.

La 17.19 añade [cronología](docs/memoria/CRONOLOGIA_17_19.md): lista cronológica pública, filtros por territorio/década/tema, selección y scroll guardables y apertura del Atlas con retorno. Ocho pruebas estáticas nuevas, 24 comprobaciones Kotlin aisladas y seis de navegación aprobadas. Suite del ZIP acumulado: 153/162 aprobadas; nueve incidencias idénticas al ZIP de entrada por ausencia de la base original. Tres pruebas Android pendientes. Siguiente desarrollo: 17.20, detalle histórico.

La 17.20 añade [detalle histórico](docs/memoria/DETALLE_17_20.md): destino interno desde Atlas, hechos e interpretaciones, evidencias trazables, bibliografía, favoritos y exploración explícita; preparación de medios y relaciones sin activar su distribución. 20 comprobaciones Kotlin aisladas y 8 pruebas estáticas nuevas aprobadas; 161/170 acumuladas, nueve incidencias preexistentes por archivos base ausentes. Android y publicación pendientes. Siguiente desarrollo: 17.21, biblioteca y buscador.

La 17.21 añade [biblioteca y buscador](docs/memoria/BIBLIOTECA_17_21.md): filtros combinables, búsqueda con tildes normalizadas, APA copiable, navegación cruzada y enlaces HTTPS con confirmación. Se muestran afirmaciones documentadas, no síntesis de publicaciones. 23 comprobaciones Kotlin aisladas y ocho pruebas estáticas nuevas aprobadas; Android y autorización editorial pendientes. Siguiente desarrollo: 17.22, rutas y reflexiones.

La 17.22 añade [rutas y reflexiones](docs/memoria/RUTAS_17_22.md): cuatro capítulos generales de lectura crítica, rutas por concepto autorizado, evidencia trazable, notas temporales y progreso opcional. Se mantienen retenidas las rutas específicas del manuscrito. 18 comprobaciones Kotlin aisladas y ocho pruebas estáticas nuevas aprobadas; faltan Gradle, Android y autorización editorial. Siguiente desarrollo: 17.23, motor educativo determinista.

La 17.23 añade el [motor educativo determinista](docs/memoria/MOTOR_EDUCATIVO_17_23.md): banco versionado, semilla explícita, pistas, alternativas equivalentes y explicación con fuente; sin penalizaciones ni persistencia. Banco público vacío hasta aprobación editorial; Retos aún no habilitado. 39 comprobaciones Kotlin aisladas y ocho pruebas estáticas nuevas aprobadas; suite 185/194. Pendientes Gradle y Android. Siguiente desarrollo: 17.24, Huellas del tiempo.

La 17.24 añade [Huellas del tiempo](docs/memoria/HUELLAS_17_24.md): ordenamiento cronológico por tarjetas, empates válidos, arrastre de un paso y botones accesibles, explicaciones con fuentes, sesiones repetibles y banco de fechas revisadas vacío. 38 comprobaciones Kotlin aisladas, seis de navegación y ocho pruebas estáticas nuevas aprobadas; suite 193/202. Pendientes Gradle, Android y autorización editorial. Siguiente desarrollo: 17.25, Detective de archivo.

La 17.25 añade [Detective de archivo](docs/memoria/DETECTIVE_17_25.md): selector de retos, pistas documentadas, identificación de eventos, alternativas textuales de medios autorizados y poses contextuales del Zorrito. Banco público vacío; 40 comprobaciones Kotlin y ocho contratos estáticos aprobados; suite 201/210. Pendientes Gradle, Android, autorización editorial y distribución multimedia. Siguiente desarrollo: 17.26.

La 17.26 añade [Conexiones vivas](docs/memoria/CONEXIONES_17_26.md): selección de acontecimientos mediante aristas aprobadas, aceptación de alternativas documentadas, lista y tarjetas, citas y distinción entre asociación y causalidad. 39 comprobaciones Kotlin y ocho contratos estáticos aprobados; suite 209/218. Pendientes Gradle, Android y autorización editorial. Siguiente desarrollo: 17.27.

La 17.27 añade [Archivo vivo y Pasaporte](docs/memoria/ARCHIVO_VIVO_17_27.md): colección por tipos, hallazgos explícitos, tres sellos voluntarios e idempotentes, acceso libre y borrado confirmado. 28 comprobaciones Kotlin y ocho contratos estáticos aprobados; suite 217/226. Android, SQLCipher, concurrencia y autorización editorial pendientes. Siguiente desarrollo: 17.28.

La 17.28 añade [cronología comparada y constelación](docs/memoria/COMPARADA_17_28.md): tres carriles proporcionales, fechas parciales e intervalos, zoom, relaciones documentadas entre acontecimientos y conceptos, navegación textual y retorno desde Atlas. 40 comprobaciones Kotlin y ocho contratos estáticos aprobados; suite 225/234. Pendientes Android, TalkBack, validación visual y autorización editorial. Siguiente desarrollo: 17.29.

La 17.29 añade [mapa histórico y archivo visual](docs/memoria/MAPA_HISTORICO_17_29.md): lugares públicos documentados, índice por territorio, capa MapLibre sobre Campus cuando hay teselas verificadas y pares fotográficos revisados con atribución. Sin permisos de ubicación ni nuevas imágenes. 34 comprobaciones Kotlin y ocho contratos estáticos aprobados; suite 233/242. Pendientes Android, locks, cartografía real y autorización editorial. Siguiente desarrollo: 17.30.

La 17.30 añade [Juegos adicionales I](docs/memoria/JUEGOS_I_17_30.md): Fragmentos, Adivina la época e Historias paralelas; validación de texto, décadas y relaciones con doble evidencia, pistas, APA y Zorrito contextual. 52 comprobaciones Kotlin y ocho contratos estáticos aprobados; suite 241/250. Bancos públicos vacíos, Android y autorización editorial pendientes. Siguiente desarrollo: 17.31.

La 17.31 añade [Juegos adicionales II](docs/memoria/JUEGOS_II_17_31.md): Hecho o interpretación, Rastreador de fuentes y Anatomía del movimiento/campus; cuatro tipos de afirmación, evidencia y síntesis revisadas, asociaciones conceptuales sin calificar opiniones. 57 comprobaciones Kotlin y ocho contratos estáticos aprobados; suite 249/258. Nueve modos intervenidos, bancos públicos vacíos; Android y autorización editorial pendientes. Siguiente desarrollo: 17.32.

La 17.32 incorpora [cierre de implementación de Memoria](docs/memoria/CIERRE_17_32.md): ejecutor conjunto JVM (16/16), ocho controles nuevos, corrección de expectativa de Archivo y prueba de migración en solo lectura, regresión Python 257/266 y prueba de humo de los nueve retos escrita. CI amplía la suite, pendiente ejecución remota. Sin autorización editorial ni acreditación de release: faltan proyecto base, compilación Android, modo avión, SQLCipher, respaldo, permisos fusionados y 16.3–16.5. Siguiente desarrollo: 16.3.


La 16.3 añade [auditoría de release](docs/release/R8_TAMANO_16_3.md): gate de 25 MiB, inventario de recursos y ABI, comprobación del mapping y rechazo de borradores. 12 pruebas sintéticas aprobadas; no se dispone de APK, configuración Gradle completa ni dispositivo. La política local-first sigue vigente.

La 16.4 incorpora [medición y perfiles base](docs/release/RENDIMIENTO_16_4.md): recolector ADB de arranque frío de proceso y PSS, comparación de mediana/p90, protocolo Macrobenchmark y matriz local-first. Doce pruebas sintéticas aprobadas; no hay perfil generado, APK ni medición real. La 16.5 añade [auditoría de accesibilidad y dependencias](docs/release/CALIDAD_16_5.md): 12 pruebas Python y 28 pares de contraste aprobados; exportación Gradle, OSV real y TalkBack pendientes. Siguiente desarrollo: 7.1.


### 7.1 — Preparación de publicación

[Documentos de publicación](docs/publicacion/README.md): borrador de política, ficha de Play, matriz de seguridad de datos y protocolo de pruebas cerradas local-first. Se corrige el sitio público desactualizado y se retira la descarga debug no verificable. No hay política publicada ni prueba iniciada, AAB/APK release ni titular confirmado. Siguiente: 16.6. Intervenidas 120/121, acreditadas 59/121.


### 16.6 — Cierre de intervención global

[Acta y guía de integración](docs/release/CIERRE_GLOBAL_16_6.md), [notas de versión en borrador](docs/publicacion/NOTAS_VERSION.md), inventario SHA-256 y comparador de APK. Regresión JVM de Memoria 16/16, Python 257/266, seguridad 0/9 por base ausente; 12/12 controles nuevos. No hay APK ni pruebas de reproducibilidad reales. 121/121 intervenidas, 59/121 acreditadas históricamente. Prioridad: recuperar repositorio completo e implementar actualización del horario sin reinstalar, verificar local-first, integrar y cerrar bloqueos de release.
