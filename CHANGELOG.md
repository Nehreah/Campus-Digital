# Manual de cambios — CampusDigital

Registro cronológico de lo implementado, cómo se verificó y qué queda pendiente.
El plan completo está en [`docs/PLAN.html`](docs/PLAN.html) y las decisiones
arquitectónicas en [`docs/ADR/`](docs/ADR/).

## Convenciones

- Cada entrada corresponde a una microfase del plan (sección 9).
- «Verificado» significa que el comando indicado se ejecutó en este equipo y
  terminó sin errores. No se marca como verificado nada que solo se haya escrito.
- Cada entrada distingue entre compilar las pruebas instrumentadas
  (`androidTest`) y ejecutarlas en un emulador o dispositivo.
- El porcentaje de avance se calcula con los tokens estimados por el propio plan
  (columna «Tokens est.»), no con el número de archivos.

## Acumulado 10 — Campus y Memoria: revisión temporal

- Incorporación de 8 tramos OSM con permiso peatonal explícito, selección de senderos alcanzables y control de extremos desconectados.
- Catálogo de revisión exclusivamente debug (48 candidatos), ocultación/restauración local y cuatro bancos históricos provisionales; catálogo público sin cambios.
- 22 pruebas cartográficas y 267 de Memoria aprobadas; dos incidencias multimedia previas. Sin compilación Android. Véase [ACUMULADO_10](docs/campus/ACUMULADO_10.md).

## Acumulado 09 — Local-first y recuperación

- Archivo de noticias vencidas sin alertas, copias verificadas redundantes, identificación de origen del horario, preferencias manuales sin reinicio destructivo y configuración de red independiente sin claves de ejemplo.
- 374 pruebas Python aprobadas (incluidas auditorías y Memoria), dos incidencias multimedia previas del entorno. Sin ejecución Kotlin ni APK. Véase [ACUMULADO_09](docs/campus/ACUMULADO_09.md).

## Acumulado 08 — Prácticas locales de Memoria

- Acceso directo a Retos; nueve prácticas metodológicas (18 ejercicios) separadas de los modos históricos. Registro voluntario en el Pasaporte y auditoría del catálogo pendiente de publicación.
- 84 pruebas de auditoría y 264 de Memoria aprobadas; dos bloqueos multimedia del entorno; sin prueba Kotlin ni APK. Véase [ACUMULADO_08](docs/campus/ACUMULADO_08.md).

## Acumulado 07 — Navegación peatonal vectorial local

- Progreso estimado, indicaciones geométricas, aviso de desvío, recálculo confirmado, destino aproximado en sendero y opción de evitar escaleras registradas. Nombres al ampliar. Auditoría de cobertura: 14 componentes.
- 84 pruebas Python aprobadas; sin prueba Kotlin ni APK. Véase [ACUMULADO_07](docs/campus/ACUMULADO_07.md).

## Acumulado 06 — Horarios y noticias independientes

- Paquetes locales separados, activación atómica, ETag por origen, rechazo de versiones de horario inferiores al APK y modo manual disponible sin paquete. Configuración editorial de horario separada, deshabilitada sin datos reales.
- 84 pruebas Python aprobadas; sin ejecución Kotlin ni APK. Véase [ACUMULADO_06](docs/campus/ACUMULADO_06.md).

## Acumulado 05 — Iconos locales, auditoría offline y APK de prueba

- Sustitución del catálogo Material Icons Extended por 24 glifos locales. Verificación de horario, base Campus y dependencias pesadas. Flujo manual de compilación y auditoría de APK FOSS debug por ABI.
- 80 pruebas Python aprobadas. Sin compilación Android por Gradle inaccesible; locks pendientes. Véase [ACUMULADO_05](docs/campus/ACUMULADO_05.md).

## Acumulado 04 — Ajustes del mapa vectorial y GPS

- Distinción de vías/senderos/escaleras, descarte de figuras fuera de cámara, controles plegables, pausa del centrado GPS durante la exploración y sugerencia manual de un nodo cercano. Vista previa derivada del OSM real.
- 21 pruebas cartográficas y 26 de auditoría superadas. Gradle 9.5.0 inaccesible; no se compiló Android. Véase [ACUMULADO_04](docs/campus/ACUMULADO_04.md).

## Acumulado 03 — Mapa real de Meléndez (15-12-2026)

- Datos vectoriales locales basados en el extracto recibido, reconstrucción de perímetro OSM, grafo peatonal real y rutas manuales con 389 nodos y 386 tramos. GPS voluntario dentro del perímetro y vista completa inicial.
- 293.813 bytes de recursos nuevos sin comprimir; 21 controles cartográficos y 26 de release aprobados. Sin APK compilada, accesos nominados ni autorización editorial de Memoria.
- Véase [ACUMULADO_03](docs/campus/ACUMULADO_03.md).

## 16.6 — Cierre de intervención global (avance parcial)

- Preflight de integración, comparación binaria de dos APK, inventario SHA-256, notas de versión internas y acta con bloqueos y matriz local-first. Doce pruebas nuevas aprobadas. Regresión Memoria JVM 16/16, Python 257/266; seguridad 0/9 por manifiesto ausente. Release 20/20, rendimiento 12/12, calidad 12/12, grafo 10/10 y editor JS 1/1 ejecutor. Once archivos base ausentes según preflight. Se retira enlace de APK inexistente del README. 121/121 intervenidas, 59/121 acreditadas históricamente; no release certificado. Horario actualizable, doble compilación y demás requisitos pendientes. Véase `docs/release/CIERRE_GLOBAL_16_6.md`.

## 7.1 — Preparación de publicación (avance parcial)

- Política de privacidad como borrador, ficha Play, matriz de seguridad de datos y protocolo de pruebas cerradas en `docs/publicacion/`. Requisitos oficiales consultados el 15 de diciembre de 2026. Se corrige el sitio público: Internet para actualizaciones, sin descarga debug inexistente ni EULA no recuperado. Ocho controles documentales nuevos; sin cuenta, AAB, política definitiva, pruebas iniciadas ni publicación. Mantener ADR 0005, horario actualizable pendiente. Intervenidas 120/121; acreditadas 59/121. Siguiente 16.6.

## 16.5 — Accesibilidad y SBOM (avance parcial)

- Control de contraste de 28 pares reales de Memoria y token táctil de 48 dp; 12 pruebas Python aprobadas. Extracción Gradle de componentes Maven resueltos por variante, generación CycloneDX 1.6 y puerta OSV en CI. Matriz manual TalkBack y local-first en `docs/release/CALIDAD_16_5.md`. Sin Gradle completo, APK ni dispositivo: no se acredita escaneo real ni accesibilidad integral. 119/121 intervenidas, 59/121 acreditadas. Siguiente 7.1.

## 16.4 — Rendimiento y perfiles base (avance parcial)

- Recolector ADB de arranque frío de proceso y PSS; compara mediana y p90 en condiciones equivalentes, valida hash del APK instalado y no borra datos. Doce pruebas sintéticas aprobadas; CI ampliada.
- Protocolo de generación versionada del perfil, Macrobenchmark y matriz local-first en `docs/release/RENDIMIENTO_16_4.md`. Sin APK, dispositivo ni Gradle completo: no se generan perfiles ni se acredita mejora de arranque. Memoria 257/266, nueve incidencias de base ausente. 118/121 intervenidas, 59/121 acreditadas. Siguiente 16.5.

## 16.3 — Auditoría de R8 y tamaño (avance parcial)

- Añade `tools/release-audit/auditar_apk.py`: verifica metadata `fossRelease`, APK universal, presupuesto de 25 MiB, recursos offline conocidos, archivos editoriales prohibidos, presencia de mapping y desglose de bytes por ABI/grupo. CI incorpora pruebas y ejecución tras `assembleFossRelease`. No publica mapping.
- 12 pruebas sintéticas aprobadas; Memoria 257/266 (mismas incidencias por base ausente). No se modifican reglas R8 ni recursos de ejecución sin el Gradle base. No hay APK real ni medición de tamaño; pendientes minificación efectiva, firma, humo release, horario inicial y persistencia offline real. Ver `docs/release/R8_TAMANO_16_3.md`. 117/121 intervenidas, 59/121 acreditadas. Siguiente 16.4.

## Anotación transversal posterior a 17.32 — Local-first

- Requisito del usuario: persistencia local de noticias, horario y demás datos consultables; conexión solo para actualizaciones y operaciones inherentemente remotas. Se incorpora ADR 0005 y se actualizan README y plan HTML con reglas de activación atómica, conservación de datos, privacidad y criterios de aceptación.
- El feed firmado ya tenía prevista la conservación de la última versión válida; se añade la actualización del horario en ejecución sin reinstalar. No se modifica código ni se acredita ninguna microfase. Pendiente integrar/verificar con el proyecto base. Se mantiene 116/121 intervenidas y 59/121 acreditadas; siguiente fase 16.3.

## 17.32 — Cierre de implementación de Memoria (avance parcial)

- Regresión conjunta JVM 16/16; corregida expectativa antigua del acceso Archivo. Ocho nuevos controles aprobados; suite 257/266, nueve incidencias por archivos base ausentes. Auditoría de seguridad global bloqueada (0/9 por manifiesto de red ausente).
- Base SQLite histórica abierta en solo lectura; comparación DDL y esquema de respaldo con 8.db, sin certificar migración real. Prueba instrumentada de los nueve retos escrita, CI ampliada, sin ejecución remota ni Android. Catálogo público vacío. Véase `docs/memoria/CIERRE_17_32.md`. Acreditación 59/121; siguiente 16.3.

## 17.31 — Juegos adicionales II (avance parcial)

- Hecho o interpretación con cuatro categorías canónicas; Rastreador de fuentes con papeles de evidencia, síntesis revisadas, APA y apertura externa confirmada; Anatomía del movimiento/campus con lecturas conceptuales no calificadas. Tres bancos públicos vacíos, nueve modos en Retos, pistas, Zorrito contextual y repetición sin penalización. Sin permisos ni almacenamiento de respuestas.
- 57 comprobaciones Kotlin aisladas y ocho contratos estáticos aprobados; suite 249/258, mismas nueve incidencias de la base ausente. Dos pruebas Android escritas, no compiladas ni ejecutadas. Acreditación 59/121. Véase `docs/memoria/JUEGOS_II_17_31.md`. Siguiente 17.32.

## 17.30 — Juegos adicionales I (avance parcial)

- Fragmentos reconstruye afirmaciones aprobadas, Adivina la época exige décadas inequívocas e Historias paralelas exige aristas revisadas y evidencia de ambos acontecimientos. Interfaz común en Retos, pistas, APA, Zorrito contextual y repetición sin penalización. Sin almacenamiento, permisos ni contenido público nuevo.
- 52 comprobaciones Kotlin aisladas y ocho contratos estáticos aprobados; suite 241/250, mismas nueve incidencias de la base ausente. Dos pruebas Android escritas, no compiladas ni ejecutadas. Pendientes Android, TalkBack y revisión editorial. Acreditación 59/121. Véase `docs/memoria/JUEGOS_I_17_30.md`. Siguiente 17.31.

## 17.29 — Mapa histórico y archivo visual (avance parcial)

- Índice por territorio, lugares públicos por ID y APA, navegación a detalle, capa GeoJSON en MapLibre con la cartografía local de Campus y respaldo textual. Pares fotográficos explícitamente revisados, créditos y lector WebP con límites y hash; registro de pares y distribución vacío. Sin ubicación del dispositivo, rutas obligatorias, ni nuevas fotos o teselas.
- 34 comprobaciones Kotlin aisladas y ocho contratos estáticos aprobados; suite 233/242, nueve incidencias de la base ausente. Dos pruebas Android escritas, no compiladas ni ejecutadas. Pendientes validación nativa, visual, TalkBack, locks y autorización editorial. Acreditación 59/121. Véase `docs/memoria/MAPA_HISTORICO_17_29.md`. Siguiente 17.30.

## 17.28 — Cronología comparada y constelación (avance parcial)

- Tres carriles con escala gregoriana común, bandas de precisión, zoom y navegación por ventana, lista alternativa; constelación focal de acontecimientos y conceptos con aristas aprobadas, fundamentos y APA, índice textual, zoom gráfico y retorno desde Atlas. Catálogo público vacío.
- 40 comprobaciones Kotlin aisladas y ocho contratos estáticos aprobados; suite 225/234, mismas nueve incidencias verificadas en 17.27. Dos pruebas Android escritas, pendientes de compilación y ejecución; TalkBack, rendimiento, validación visual y autorización editorial pendientes. Acreditación 59/121. Véase `docs/memoria/COMPARADA_17_28.md`. Siguiente 17.29.

## 17.27 — Archivo vivo y Pasaporte (avance parcial)

- Colección privada por tipo, favoritos separados de hallazgos, tres sellos deterministas de registro voluntario, referencias vigentes únicamente, retorno desde Lecturas y detalle, borrado confirmado y acceso libre. Sin nuevas tablas ni telemetría.
- 28 comprobaciones Kotlin aisladas y ocho contratos estáticos aprobados; suite 217/226, nueve incidencias de la base ausente. Dos pruebas Android escritas, pendientes de compilación y ejecución; SQLCipher, concurrencia y autorización editorial pendientes. Acreditación 59/121. Véase `docs/memoria/ARCHIVO_VIVO_17_27.md`. Siguiente 17.28.

## 17.26 — Conexiones vivas (avance parcial)

- Emparejamiento por aristas aprobadas, alternativas documentadas equivalentes, citas por conexión y distinción entre asociación y causalidad. Lista accesible y tarjetas opcionales, sesiones deterministas y repetición sin penalización ni persistencia. Catálogo público vacío.
- 39 comprobaciones Kotlin aisladas y ocho contratos estáticos aprobados; suite 209/218, mismas nueve incidencias de la base ausente. Dos pruebas Android escritas, pendientes de compilación y ejecución; autorización editorial pendiente. Acreditación 59/121. Véase `docs/memoria/CONEXIONES_17_26.md`. Siguiente 17.27.

## 17.25 — Detective de archivo (avance parcial)

- Selector de Retos, identificación de acontecimientos por pistas revisadas, distractores publicados, descripciones textuales de medios autorizados, retroalimentación con citas, repetición y poses contextuales estáticas del Zorrito. Banco público vacío y distribución visual retenida.
- 40 comprobaciones Kotlin aisladas y ocho contratos estáticos nuevos aprobados; suite 201/210 con nueve incidencias de archivos base ausentes. Dos pruebas Android escritas, pendientes de compilación y ejecución; Gradle, TalkBack, animación y autorización editorial pendientes. Acreditación 59/121. Véase `docs/memoria/DETECTIVE_17_25.md`. Siguiente 17.26.

## 17.24 — Huellas del tiempo (avance parcial)

- Retos habilita Huellas del tiempo con motor cronológico determinista, empates exactos intercambiables, exclusión de fechas ambiguas, botones de ordenamiento y arrastre de una posición, explicaciones y citas. Banco específico vacío hasta revisión editorial; sesiones temporales sin penalización ni persistencia.
- 38 comprobaciones Kotlin aisladas, seis de navegación y ocho pruebas estáticas nuevas aprobadas; suite 193/202, nueve incidencias por ausencia de archivos base. Dos pruebas Android escritas, pendientes junto a gestos, teclado y TalkBack. Acreditación 59/121. Véase `docs/memoria/HUELLAS_17_24.md`. Siguiente 17.25.

## 17.23 — Motor educativo determinista (avance parcial)

- Motor común offline con sesiones por semilla, banco revisado y versionado, control de evidencia, alternativas equivalentes, pistas y retroalimentación con cita. Repetición sin penalización ni persistencia. El banco público permanece vacío; Retos no se habilita.
- 39 comprobaciones Kotlin aisladas y ocho pruebas estáticas nuevas aprobadas; suite 185/194 con nueve incidencias por ausencia de archivos base. Gradle/Android y autorización editorial pendientes. Acreditación 59/121. Véase `docs/memoria/MOTOR_EDUCATIVO_17_23.md`. Siguiente 17.24.

## 17.22 — Rutas y reflexiones (avance parcial)

- Cuatro capítulos libres de lectura crítica y convivencia, rutas por concepto aprobado con afirmaciones y evidencias trazables, navegación a detalle, notas temporales sin persistencia y progreso explícito opcional limitado a capítulos generales. Se conserva la capa editorial retenida; sus rutas específicas no se publican.
- 18 comprobaciones Kotlin aisladas y ocho pruebas estáticas nuevas aprobadas; suite de Memoria 177/186, nueve incidencias por ausencia de la base original. Dos pruebas Android escritas, pendientes. Acreditación 59/121 sin cambios. Véase `docs/memoria/RUTAS_17_22.md`. Siguiente 17.23.

## 17.21 — Biblioteca y buscador (avance parcial)

- Biblioteca offline con búsqueda insensible a tildes, filtros combinables por autor, año, tipo y territorio, referencias APA copiables, enlaces originales HTTPS con dominio visible y confirmación externa, navegación cruzada con el detalle histórico y conservación del estado. Las afirmaciones documentadas no sustituyen síntesis integrales de publicaciones; sin nuevas autorizaciones ni copias.
- 23 comprobaciones Kotlin aisladas y ocho pruebas estáticas nuevas aprobadas; suite de Memoria 169/178, nueve incidencias por archivos base ausentes. Dos pruebas Android escritas, pendientes. Acreditación 59/121 sin cambios. Véase `docs/memoria/BIBLIOTECA_17_21.md`. Siguiente 17.22.

## 17.20 — Detalle histórico (avance parcial)

- Destino interno por ID desde Atlas, hechos e interpretaciones diferenciados, evidencia con papel y localizador, referencias APA deduplicadas, marcador y exploración explícitos, y preparación de medios y relaciones. Sin ampliar la distribución autorizada; el contexto se muestra sin inferir relevancia.
- 20 comprobaciones Kotlin aisladas y ocho pruebas estáticas nuevas aprobadas; suite acumulada 161/170, nueve incidencias preexistentes por ausencia del proyecto base. Dos pruebas Android escritas, pendientes. Catálogo vacío, visualización de medios y validación Android pendientes. Acreditación 59/121 sin cambios. Véase `docs/memoria/DETALLE_17_20.md`. Siguiente 17.21.

## 17.19 — Cronología (avance parcial)

- Lista cronológica pública offline, filtros combinables por territorio, década y tema, fechas editoriales y precisión explícita, selección por ID, estado guardable y apertura del Atlas con retorno. Catálogo vacío por autorización editorial pendiente.
- Ocho pruebas estáticas nuevas y 24 comprobaciones Kotlin aisladas aprobadas; seis comprobaciones de navegación aprobadas. Suite acumulada del ZIP: 153/162 aprobadas; una falla y ocho errores idénticos a los del ZIP 17.18 sin proyecto original. Tres pruebas Android escritas, pendientes. Acreditación 59/121 sin cambios. Véase `docs/memoria/CRONOLOGIA_17_19.md`. Siguiente 17.20.

## 17.18 — Inicio y territorios (avance parcial)

- Portada editorial con Zorrito vectorial, tres tarjetas territoriales con recuentos reales, buscador, accesos secundarios y continuación del último acontecimiento público explorado. Inicio no depende del progreso; no modifica datos privados. Selecciones internas mediante savedStateHandle sin cambiar rutas.
- Ocho pruebas estáticas nuevas (154 acumuladas) y diez comprobaciones Kotlin aisladas aprobadas; dos pruebas instrumentadas nuevas escritas, no ejecutadas. Catálogo público vacío; Gradle y renderizado Android pendientes. Acreditación 59/121 sin cambios. Véase `docs/memoria/INICIO_17_18.md`. Siguiente 17.19.

## 17.17 — Navegación de Memoria (avance parcial)

- Etiqueta Memoria, ruta `historia` como grafo anidado, ocho accesos internos y una sola barra inferior. Selección por jerarquía, restauración declarativa, regreso al índice y protección contra aperturas duplicadas. Atlas y Pasaporte conservan funciones locales; seis secciones en preparación.
- 8 pruebas Python nuevas (146 acumuladas), 6 comprobaciones Kotlin aisladas; 3 pruebas instrumentadas escritas, no ejecutadas. Gradle y pruebas reales de navegación, muerte del proceso y enlaces profundos pendientes. Sin nuevos permisos, dependencias ni enlaces externos. Acreditación 59/121 sin cambios. Véase `docs/memoria/NAVEGACION_17_17.md`. Siguiente 17.18.

## 17.16 — Progreso privado (avance parcial)

- Migración aditiva SQLDelight 7→8, cuatro tablas, repositorio de dominio, favoritos/exploraciones, intentos y sellos idempotentes, borrado confirmado y extensión del respaldo cifrado; las copias antiguas preservan el progreso local.
- 8 pruebas SQLite/Python nuevas (138 acumuladas), 8 comprobaciones Kotlin aisladas y auditoría estática aprobadas. Pruebas JDBC escritas; Gradle bloqueado por DNS, pendientes SQLCipher, restauración real y Compose. Acreditación 59/121 sin cambios. Véase `docs/memoria/PROGRESO_PRIVADO_17_16.md`. Siguiente 17.17.

## 17.15 — Catálogo público offline (avance parcial)

- Proyección con autorización final individual y hash; no publica los 48 hechos aprobados provisionalmente. Asset v1 vacío, preserva lectura Ley 30 y marco teórico fuera del APK.
- Lector Kotlin Serialization, validador público, repositorio Flow, caché AtomicFile con digest, filtros y pantalla provisional de búsqueda. Verificación de proyección en CI.
- 10 pruebas Python nuevas (130 acumuladas) y 6 grupos JVM aislados con decodificador inyectado aprobados. Seis pruebas del lector real escritas, no ejecutadas. Pendientes Gradle, Compose, persistencia Android y revisión humana. Acreditación 59/121 sin cambios. Véase `docs/memoria/CATALOGO_OFFLINE_17_15.md`. Siguiente 17.16.

## 17.14 — Pipeline multimedia (avance parcial)

- Inventario de siete apariciones, tres originales distintos retenidos por derechos o acceso. No se descargan fotos ni se extrae la figura del manuscrito.
- Generador offline de ZIP de revisión, 11 vectores y cuatro spritesheets (77 544 bytes), hashes, créditos, textos alternativos, límites y conversión WebP sin recorte; salida no publicable.
- 11 pruebas Python nuevas y 120 acumuladas aprobadas. Pendientes derechos, originales reales, aprobación artística y Android/AAB. Acreditación 59/121 sin cambios. Véase `docs/memoria/PIPELINE_MULTIMEDIA_17_14.md`. Siguiente 17.15.

## 17.13 — Marco del manuscrito (avance editorial provisional)

- Profundización de caudillismo: protagonismo, reconocimiento personal, asistencia visible y trabajo sin cámaras; hipótesis retenida con cuatro criterios de contraste y tres preguntas, sin atribuciones individuales.

- Ampliación de Problemáticas: fragmentación organizativa, caudillismo, relevo generacional y despotismo ilustrado como analogía. Se distinguen síntesis del manuscrito e hipótesis nuevas; cuatro ejes retenidos, sin publicación ni modificación de las afirmaciones históricas.

- Cinco dimensiones de estudio y narrativa transversal; seis conceptos, seis rutas y 18 preguntas/vínculos. Cinco síntesis de resultados retenidas, diferenciadas de hechos históricos; sin testimonios ni datos identificables.
- Discrepancia entre periodos de metodología y ética registrada, sin resolverla por inferencia. Se conserva y vincula la lectura de financiación de Ley 30 a dos rutas.
- 100 pruebas Python aprobadas (11 nuevas) y validador Kotlin/JVM aislado aprobado (162 incidencias de publicación esperadas); autorización editorial, contraste de obras teóricas e integración Android pendientes. Véase `docs/memoria/MARCO_MANUSCRITO_17_13.md`. Acreditación 59/121 sin cambios; siguiente 17.14.

## 17.12 — Revisión América Latina II (avance editorial provisional)

- Capa encadenada de quince hitos regionales, 14 fuentes (10 nuevas, cuatro normalizadas), 21 respaldos acotados; las interpretaciones siguen retenidas.
- Auditoría bibliográfica preliminar de las 14 fichas con referencias APA provisionales, enlaces preferentes y trazabilidad; se conserva la lectura de financiación de la Ley 30.
- 89 pruebas Python aprobadas y validador Kotlin/JVM aislado: 50 alias, 137 incidencias de publicación esperadas. Sin acreditación de Gradle ni publicación.
- Véase [`docs/memoria/REVISION_LATAM_17_12.md`](docs/memoria/REVISION_LATAM_17_12.md). Siguiente 17.13; cierre técnico M16 diferido.

## 17.11 — Revisión América Latina I (avance editorial provisional)

- Siete hitos regionales revisados; siete interpretaciones retenidas. Cinco fuentes nuevas y cuatro normalizadas, diez respaldos y una asociación contextual. Lectura complementaria sobre artículos 86 y 87 de Ley 30 y reforma de 2026, vinculada a cinco hitos, sin modificar capas anteriores. Véase `docs/memoria/REVISION_LATAM_17_11.md`.
- **Verificación parcial:** 80 pruebas Python (7 nuevas), validador Kotlin/JVM y 50 alias aprobados; 179 incidencias de publicación esperadas en catálogo canónico. Lectura no integrada al APK. Avance acreditado 59/121; 36 microfases parciales. Siguiente 17.12.

## 17.10 — Revisión Colombia II (avance editorial provisional)

- Ocho hitos nacionales restantes, ocho hechos acotados aprobados provisionalmente y ocho interpretaciones retenidas. Cinco fuentes normalizadas y cuatro nuevas, diez respaldos y dos asociaciones contextuales. Véase `docs/memoria/REVISION_COLOMBIA_17_10.md`.
- **Verificación parcial:** 73 pruebas Python (10 nuevas) y validador Kotlin/JVM aprobados; 202 incidencias de publicación esperadas. Pendientes fuentes primarias, revisión humana y Gradle. Avance acreditado 59/121; 35 microfases parciales. Siguiente 17.11.

## 17.09 — Revisión Colombia I (avance editorial provisional)

- Siete hitos nacionales; seis hechos aprobados provisionalmente, uno retenido por discrepancia cronológica y siete interpretaciones retenidas. Siete referencias en capa, ocho respaldos aprobados y dos pendientes. Véase `docs/memoria/REVISION_COLOMBIA_17_09.md`.
- **Verificación parcial:** 63 pruebas Python (9 nuevas) y validador Kotlin/JVM aprobados; 229 incidencias de publicación esperadas. Pendientes documentos primarios, revisión humana y Gradle. Avance acreditado 59/121; 34 microfases parciales. Siguiente 17.10.

## 17.08 — Revisión Cali/Univalle II (avance editorial provisional)

- Nueve hitos locales: ocho hechos aprobados provisionalmente, uno retenido por discrepancia 1980/1981 y nueve interpretaciones retenidas. Seis referencias en capa, diez respaldos aprobados y tres pendientes. Se conserva la extracción y revisión 17.07. Véase `docs/memoria/REVISION_LOCAL_17_08.md`.
- **Verificación parcial:** 54 pruebas Python (10 nuevas) y validador Kotlin/JVM aislado aprobados; 242 incidencias de publicación esperadas. Pendientes revisión humana, documentos primarios y Gradle. Avance acreditado 59/121, 33 microfases parciales. Siguiente 17.09.

## 17.07 — Revisión Cali/Univalle I (avance editorial provisional)

- Cuatro hitos locales de 1945–1971, cuatro hechos acotados con evidencia localizada, cuatro interpretaciones retenidas, siete fuentes normalizadas (dos nuevas), siete respaldos. Capa separada y combinador con SHA-256, sin alterar extracción original. Véase `docs/memoria/REVISION_LOCAL_17_07.md`.
- **Verificación parcial:** ocho pruebas Python nuevas y 36 anteriores aprobadas; validación Kotlin/JVM de catálogo combinado superada. 265 incidencias de publicación esperadas. Pendientes revisión humana, fuentes primarias, referencia UIS y Gradle. Avance acreditado 59/121, 32 microfases parciales. Siguiente 17.08.

## 17.06 — Extractor del atlas (avance, validación editorial pendiente)

- Parser HTML/JSON sin ejecución, mapa de 50 IDs/alias persistentes, catálogo editorial de 50 hitos (22/15/13), 100 afirmaciones, 45 referencias y 86 asociaciones documentales pendientes. Inventario de 14 fichas, dos incidencias de fechas por década y trazabilidad del original sin cambios. Véase `docs/memoria/EXTRACTOR_ATLAS_17_06.md`.
- **Verificación parcial:** 10 pruebas Python nuevas y 26 anteriores aprobadas; regeneración idéntica. No se consultaron las fuentes externas ni se acredita contenido publicado. Pendientes revisión documental, serialización y Gradle. Avance acreditado 59/121; 31 microfases parciales. Siguiente desarrollo 17.07 (revisión Cali/Univalle I).

## 17.05 — Esquema canónico de Memoria (avance, validación pendiente)

- Modelos Kotlin común en `:core:model` y reglas en `:core:domain`: identidad persistente, fechas parciales y orden, acontecimientos, fuentes, afirmaciones, evidencias, medios, lugares, conceptos, relaciones, alias y revisión. Validación estructural y de elegibilidad editorial declarada. Sin importación de datos históricos ni dependencias nuevas. Véase `docs/memoria/ESQUEMA_CANONICO_17_05.md`.
- **Verificación parcial:** doce grupos Kotlin/JVM aislados aprobados; pendientes Gradle, serialización, extracción, almacenamiento y revisión documental. Avance acreditado 59/121; 30 microfases parciales. Siguiente desarrollo 17.06 (extractor del atlas).

## 17.04 — Zorrito Cañero pixel art (avance, validación pendiente)

- Veinte sprites de 48 × 48, 16 colores, cuatro hojas nodpi, pivote estable, tiempos por frame, generador, manifiesto SHA-256 y hoja de revisión. Canvas Compose reutilizable con escala física entera, filtro desactivado, pausa por visibilidad, movimiento reducido y hallazgo de una sola reproducción. Sin dependencias nuevas ni integración anticipada en la pantalla. Véase `docs/memoria/ZORRITO_PIXEL_17_04.md`.
- **Verificación parcial:** siete pruebas Python nuevas y cuatro ciclos Kotlin con seis casos de escala aprobados; 19 pruebas anteriores de Memoria aprobadas. Pendientes aprobación artística, Gradle/AAPT2, Compose y preferencias de visibilidad/movimiento en dispositivo. Avance acreditado 59/121; 29 microfases parciales. Siguiente desarrollo 17.05 (esquema canónico).

## 17.03 — Zorrito Cañero editorial (avance, validación pendiente)

- Modelo gris original vectorial a partir de la dirección del mockup móvil, seis poses y cinco bustos, hoja maestra, silueta, paleta y generador reproducible. Once SVG y WebP transparentes de trabajo, once VectorDrawable en el módulo historia, manifiesto SHA-256 y licencia propuesta GPL-3.0-or-later. Sin siglas institucionales, fondos incrustados ni integración de pantalla anticipada. Véase `docs/memoria/ZORRITO_EDITORIAL_17_03.md`.
- **Verificación parcial:** siete pruebas Python aprobadas, revisión visual de la hoja maestra con CairoSVG. Pendientes aprobación artística, AAPT2 y renderizado en Android. Avance acreditado 59/121; 28 microfases parciales. Siguiente desarrollo 17.04 (pixel art).

## 17.02 — Sistema visual de Memoria (avance, validación pendiente)

- Tema anidado Material 3 claro/oscuro, tokens semánticos del mockup móvil gris, tipografía local de respaldo, seis componentes reutilizables, nueve estados visuales y cuatro previews (320 dp/200%, 360×800 y 393×852). Sin cambio del shell, ruta, tema global ni dependencias. Véase `docs/memoria/SISTEMA_VISUAL_17_02.md`.
- **Verificación parcial:** seis pruebas Python aprobadas (22 pares de texto y 8 de controles), tokens puros compilados con kotlinc. Tres pruebas instrumentadas escritas, no ejecutadas. Gradle y descarga de fuentes bloqueados por DNS; Plus Jakarta Sans/Lora con licencias, renderizado y accesibilidad pendientes. Avance acreditado 59/121; 27 microfases parciales. Siguiente desarrollo 17.03 (zorrito editorial gris).

## 17.01 — Auditoría de entrada a Memoria (avance, validación pendiente)

- Por decisión del propietario, M17 se adelanta y 16.3–16.5 pasan al cierre anterior a 7.1/16.6. IDs y 121 microfases conservados. Se mantiene la ruta `historia`, cinco destinos, SQLDelight/SQLCipher y las protecciones existentes.
- Auditor reproducible en `tools/memoria-build/auditar_base.py`, acta y registro de hashes en `docs/memoria/`. 50 eventos inventariados sin ejecutar HTML, 41 IDs de fuentes; APK debug histórico medido (no release), fuentes y cartografía real ausentes. No se incorpora el borrador al APK.
- **Verificación parcial:** seis pruebas Python nuevas, nueve de seguridad, diez del grafo y suite del editor aprobadas. Gradle 9.5.0 bloqueado por `UnknownHostException`; sin rama Git, compilación, medición release ni pruebas Android. Avance acreditado 59/121; 26 microfases parciales. Siguiente desarrollo 17.02 (sistema visual); no publicar antes de completar las validaciones.

## 16.2 — Auditoría de permisos y seguridad (avance, validación pendiente)

- Inventario de 13 permisos declarados y revisión de cuatro manifiestos propios, reglas de exclusión de respaldo y transferencia D2D, TLS solo con CA del sistema y HTTP deshabilitado, comprobación explícita de lectura de anexos y rechazo de URL vacías en cliente de red. Auditoría estática Python y pruebas integradas en CI; ver `SECURITY.md`.
- **Verificación parcial:** nueve pruebas Python superadas y tres comprobaciones aisladas Kotlin/JVM sobre URL vacías o HTTP. Pendientes Gradle, manifiestos fusionados de Play y FOSS, análisis del APK, dependencias y pruebas reales Android. Avance acreditado 59/121. Siguiente desarrollo 16.3.

## 16.1 — Copias de seguridad cifradas (avance, validación pendiente)

- Exportación e importación de diez tablas privadas mediante selector SAF, formato `.cdbak` v1: PBKDF2-HMAC-SHA256 600.000 iteraciones, AES-256-GCM por registros numerados y fin autenticado. No se exportan claves del dispositivo, páginas SQLCipher, ni DataStore independiente. Límites explícitos y restauración confirmada por reemplazo en transacción; no fusiona registros. Recarga del perfil e intento de reconstruir recordatorios después de confirmar.
- **Verificación parcial:** diez pruebas de criptografía Kotlin/JVM aisladas superadas; códec de las diez tablas compilado con adaptadores temporales de la API SQLDelight, sin ejecutar ese driver. Consultas de validación y contrato contrastados con SQLite v7. Prueba JDBC escrita, no ejecutada. Pendientes Gradle, integración SQLCipher, Compose, SAF y migración real entre dispositivos. Véase `docs/seguridad/RESPALDO.md`. Avance acreditado 59/121. Siguiente desarrollo 16.2; Memoria permanece al final.

## 14.10 — Objetos perdidos: pantalla y correo (avance, validación pendiente)

- Nuevo destino en Asuntos, acceso a caché verificada al abrir, actualización manual bajo la preferencia de imágenes solo Wi-Fi del feed. Sin origen o clave configurados se muestra indisponibilidad. Búsqueda sin tildes, filtros por estado, orden por fecha y paginación de diez avisos. Fotos locales verificadas por el repositorio; se comprueban las dimensiones y se reduce su resolución durante la decodificación. Créditos visibles. No se muestra un catálogo vencido.
- Reporte perdido/encontrado mediante confirmación del destinatario y borrador genérico `ACTION_SENDTO`/`mailto`, sin envío automático, adjuntos, datos de perfil ni ubicación automática. Sin buzón autorizado se desactiva el botón. Configuración de producción deliberadamente vacía; las claves de prueba del feed no se reutilizan. No se incluyen avisos ficticios.
- **Verificación parcial:** seis pruebas de lógica Kotlin ejecutadas con aserciones kotlin.test en un runner temporal, sin Gradle. Prueba instrumentada de navegación y estado no configurado escrita, no ejecutada. Pendientes Gradle, Compose, firma Tink, imágenes reales, TalkBack y correo desde Android. Avance acreditado 59/121. Siguiente desarrollo 16.1 (backup cifrado). Memoria permanece al final.

## 14.9 — Objetos perdidos: dominio, catálogo firmado y CLI (avance, validación pendiente)

- Esquema v1 independiente con identificadores, título, descripción, lugar o fecha, estado perdido/encontrado/entregado e imagen WebP opcional con atribución. Reutiliza validadores del feed, rechaza campos desconocidos, identificadores duplicados, correos/teléfonos detectables y metadatos inválidos. Revisión editorial manual obligatoria.
- Repositorio con origen HTTPS y conjunto de claves específicos inyectados, firma Ed25519 sobre bytes exactos, coincidencia de kid, expiración y versión creciente; caché de catálogo e imágenes en paquete único con reemplazo atómico, ETag y reutilización de imágenes por SHA-256. Ante fallo, solo se entrega el último catálogo íntegro y vigente. El límite inicial es 256 KiB de JSON, 200 registros, 40 imágenes distintas de hasta 300 KiB y 13 MiB de caché. No es un contador antirretroceso resistente a eliminación de archivos locales.
- CLI `feedctl objetos validar|firmar|verificar`, verificación de imágenes locales y firma separada. No incluye claves, servidor, reportes reales ni pantalla. Guía en `content/objetos/README.md`. El correo de recepción sigue sin confirmarse.
- **Verificación parcial:** seis grupos de pruebas aisladas Kotlin/JVM ejecutados (cinco de repositorio/esquema y uno de CLI); Ed25519 real del JDK, adaptador temporal de serialización antigua y Tink no ejecutado. Pendientes Gradle/JUnit, biblioteca oficial, Tink Android, decodificación visual, origen y clave reales. Avance acreditado 59/121; siguiente 14.10 (pantalla y correo). Memoria permanece al final.

## 14.8 — Organizaciones estudiantiles (avance, validación pendiente)

- Se habilita el destino Organizaciones en Autosuficiencia y se reutiliza la interfaz de fichas desplegables. Seis fichas, cinco fuentes institucionales, lectura local y enlaces externos. Se distingue la autonomía de las agrupaciones de la representación institucional. No se incluyen contactos personales, afiliaciones, listados de integrantes, ni afirmaciones sobre grupos actualmente activos. No se agregan permisos ni dependencias.
- Fuentes consultadas el 14 de diciembre de 2026: [Asuntos Estudiantiles](https://vicebienestar.univalle.edu.co/desarrollo-humano-y-promocion-socioeconomica/programa-de-asuntos-estudiantiles), [Semilleros](https://dipfai.univalle.edu.co/investigacion-y-postgrados/semilleros-de-investigacion), [Cultura](https://vicebienestar.univalle.edu.co/area-de-cultura), [Arquitectura](https://arquitectura.univalle.edu.co/estudiantes-arquitectura/grupos-estudiantiles) y [Comunicación Social](https://comunicacionsocial.univalle.edu.co/estudiantes/grupos-estudiantiles). Contenido orientativo, no directorio oficial.
- **Verificación parcial:** once pruebas Kotlin aisladas (seis de catálogo y cinco de navegación) ejecutadas con aserciones JUnit temporales. Prueba instrumentada añadida y navegación de regresión actualizada, sin ejecución. Pendientes Gradle, Compose, Android, accesibilidad y revisión editorial. Avance acreditado 59/121. Siguiente 14.9 (Objetos perdidos: dominio, JSON firmado y CLI). Memoria permanece al final.

## 14.7 — Consejos y representantes estudiantiles (avance, validación pendiente)

- Dos destinos Compose con nueve fichas desplegables, referencias por ficha, enlaces externos y acceso cruzado. Se distingue el CEU y los consejos estudiantiles de facultad de los órganos colegiados institucionales. No se publican nombres, contactos, afiliaciones ni resultados electorales; la convocatoria 2026–2028 se presenta como antecedente documental, no como elección abierta ni acreditación de titulares. Lectura local sin dependencias nuevas. Contenido informativo, no reglamento oficial.
- Fuentes oficiales consultadas el 14 de diciembre de 2026: [Reglamento de pregrado](https://secretariageneral.univalle.edu.co/reglamento-estudiantil-pregrado), [Estatuto General](https://secretariageneral.univalle.edu.co/estatuto-general), [Consejo Superior](https://secretariageneral.univalle.edu.co/consejo-superior), [Consejo Académico](https://secretariageneral.univalle.edu.co/consejo-academico), [Representación en Ingeniería](https://ingenieria.univalle.edu.co/representantes-estudiantiles-de-la-facultad-de-ingenieria), [procesos electorales](https://secretariageneral.univalle.edu.co/index.php/eleccion-representante-estudiantil-cs-ca-cf) y [Artes Integradas](https://fai.univalle.edu.co/eleccion-de-representantes/11-eleccion-de-representantes). Se consultaron las páginas públicas; no se certificó la totalidad de normas enlazadas ni la vigencia de cada titular.
- **Verificación parcial:** cuatro pruebas Kotlin de catálogo y cinco de navegación ejecutadas de forma aislada con aserciones temporales. Pruebas instrumentadas actualizadas, sin ejecución. Pendientes Gradle, Android, accesibilidad, apertura de enlaces desde el dispositivo y aprobación editorial. Avance acreditado 59/121; siguiente desarrollo 14.8 (Organizaciones estudiantiles). Memoria permanece al final.

## 14.6 — Formulario y generación Word de relatoría (avance, validación pendiente)

- Formulario Compose desplegable en La Asamblea. Identificación, agenda, desarrollo, mociones con resultados registrados, varios y compromisos. Filas dinámicas (hasta 30 por sección), validación de fecha ISO, horas, votos y texto XML; firmas manuales. Borrador en memoria, sin persistencia propia ni red; se puede perder al recrear o salir de la pantalla. Se conserva la descarga en blanco.
- Generador Kotlin/JVM sin nuevas dependencias: usa la plantilla empaquetada, verifica el contrato de 23 marcadores, clona filas y escribe texto mediante DOM con saltos Word; conserva las demás partes ZIP. Genera antes de abrir SAF, nombre sugerido por fecha, guarda solo por elección explícita; no certifica mayorías ni firmas. Fallos de escritura pueden dejar un archivo incompleto en el proveedor elegido.
- **Verificado parcialmente:** ocho grupos de comprobaciones Kotlin ejecutadas contra la plantilla real, dos páginas de un ejemplo renderizadas y revisadas en LibreOffice. Cinco pruebas JUnit y una prueba instrumentada añadidas, sin ejecución oficial. Pendientes Gradle, Compose/Android, selector SAF real, Microsoft Word, accesibilidad y documentos extensos. Avance oficial 59/121; siguiente desarrollo 14.7 (Consejos y representantes). Memoria permanece al final.

## 14.5 — Plantilla de relatoría Word (avance, validación pendiente)

- Dos plantillas editables A4: versión en blanco y base técnica con marcadores para 14.6. Identificación, quórum, agenda, desarrollo, mociones y votaciones, compromisos y firmas.
- Descarga sin conexión mediante SAF desde La Asamblea; se incluye el recurso en el source set Android. Se utiliza Activity Compose ya presente en otros módulos; ajuste provisional del lockfile, pendiente regeneración.
- Verificado: apertura y renderizado de ambas plantillas en LibreOffice, dos páginas por archivo; estructura OOXML y marcadores. Pendientes Microsoft Word, Gradle, compilación Android y prueba del selector. Avance acreditado 59/121; siguiente 14.6.

## 14.4 — La Asamblea: alarma de moderación (avance, validación pendiente)

- `:platform:notifications` programa un aviso único mediante `setAlarmClock` cuando Android autoriza alarmas exactas; alternativa aproximada `setAndAllowWhileIdle` con reloj monotónico. Receptor explícito no exportado, token de programación, validación de arranque y consumo único; pausa, reinicio y salida cancelan la alarma. No se reprograma tras reiniciar el dispositivo. Avisos con retraso superior a cinco minutos se descartan. Cambios de reloj civil pueden alterar la puntualidad de `setAlarmClock`; se rechazan entregas prematuras y se reprograman.
- Canal independiente de notificaciones con sonido y vibración configurables por Android. Solicitud explícita de permisos, sin pantalla completa ni anulación de No molestar; opción de mantener la pantalla encendida mientras corre el temporizador. Después de cambiar permisos se puede actualizar el aviso. La pantalla bloqueada y la puntualidad no se garantizan sin permisos o con restricciones del sistema. No se guardan nombres ni turnos en la alarma. Puerto inyectado desde app, sin nuevas bibliotecas.
- **Verificado parcialmente:** siete pruebas Kotlin aisladas de política y seis de regresión (aserciones temporales), 13 en total. Gradle bloqueado al descargar la distribución. Pendientes compilación Android, prueba de pantalla bloqueada, rotación, permiso denegado/revocado, sonido, vibración y Doze. Avance oficial 59/121. Siguiente desarrollo 14.5 (plantilla de relatoría).
- Documentación: [alarmas Android](https://developer.android.com/develop/background-work/services/alarms) y [canales de notificación](https://developer.android.com/reference/android/app/NotificationChannel).

## 14.3 — La Asamblea: temporizador de moderación (avance, validación pendiente)

- Estado independiente de Android y reloj monotónico `SystemClock.elapsedRealtime()` en la UI, sin contar ticks acumulados. Perfiles orientativos de 1, 2, 3 y 5 minutos; pausa, reanudación, reinicio y extensión de 30 segundos, con límite provisional de 60 minutos restantes. Elegir perfil reinicia el turno solo cuando está detenido. El tiempo agotado se indica visualmente y no concede ni cambia turnos automáticamente.
- Cola FIFO numerada (máximo 100 turnos pendientes), agregar, quitar y avanzar manualmente con reloj detenido. No se solicitan nombres, afiliaciones ni datos de contacto. Estado local restaurable mediante `rememberSaveable` durante recreaciones de la pantalla; salir de La Asamblea descarta la sesión. No se garantiza recuperación tras reiniciar el dispositivo. Sin base de datos nueva, red, permisos ni dependencias añadidas. Sonido, vibración y alarmas se reservan a 14.4.
- **Verificado parcialmente:** seis pruebas nuevas de lógica compiladas y ejecutadas con Kotlin y aserciones JUnit temporales, sobre reloj, pausa, extensiones, perfiles, FIFO y límites. Se añadió una prueba instrumentada de perfil, extensión y cola; no se ejecutó. `bash gradlew --offline :feature:asuntos:compileDebugKotlin :app:testFossDebugUnitTest` no pudo iniciar por fallo de descarga de Gradle. Pendientes compilación Compose, JUnit oficial, rotación, accesibilidad y comportamiento en dispositivo. Avance oficial 59/121; siguiente desarrollo 14.4 (alarma). Memoria permanece al final.

## 14.2 — La Asamblea: contenido (avance, validación pendiente)

- Cuatro fichas desplegables sobre asamblea, moderación, relatoría y mociones, y siete entradas orientativas de catálogo. Configuración editorial versionada en `CatalogoAsamblea.kt`, separada de Compose; puede sustituirse tras revisión del reglamento aplicable. No se afirma que exista un número universal de mociones ni se codifican mayorías automáticas. No es un reglamento oficial de Univalle.
- Fuentes consultadas el 14 de diciembre de 2026: [Reglamento estudiantil de pregrado, Secretaría General de Univalle](https://secretariageneral.univalle.edu.co/reglamento-estudiantil-pregrado) (referencia normativa institucional); [Robert’s Rules of Order, preguntas frecuentes](https://robertsrules.com/frequently-asked-questions/) (procedimiento general); [UT Dallas, guía de procedimiento](https://hr.utdallas.edu/employees/erg/roberts-rules/) (ejemplos orientativos). Textos redactados en español, no transcripciones. Enlaces abren navegador externo por acción explícita; contenido local sin nuevas dependencias.
- **Verificado parcialmente:** nueve pruebas aisladas con Kotlin 1.9 y aserciones temporales (cuatro de catálogo y cinco de navegación anterior). Se actualizó la prueba instrumentada y se agregó la de expansión de moción; no se ejecutaron. `bash gradlew --offline :feature:asuntos:compileDebugKotlin :app:testFossDebugUnitTest` bloqueado por `UnknownHostException: services.gradle.org` al descargar Gradle 9.5.0. Pendientes compilación, pruebas UI, accesibilidad y aprobación editorial. Temporizador y relatoría documental se reservan a 14.3–14.6. Avance oficial 59/121. Siguiente desarrollo 14.3; Memoria sigue como último módulo funcional.

## 14.1 — Asuntos estudiantiles: pantallas (avance, validación pendiente)

- Portada nativa Compose con tres opciones; Denuncias y Consejería muestran avisos de servicio no operativo, sin formularios, almacenamiento ni transmisión de datos sensibles. Se aclara que el proyecto es independiente y que estas pantallas no son servicios de emergencia.
- Autosuficiencia permite navegar a La Asamblea, Consejos, Representantes y Organizaciones. Los cuatro destinos son informativos provisionales; no se anticipan las herramientas de M14.2–14.10. Estado de navegación local restaurable por ID y retorno mediante botón o BackHandler de la app. Se conserva el sistema de diseño y no se añaden dependencias.
- **Verificado parcialmente:** cinco pruebas de lógica compiladas y ejecutadas de forma aislada con Kotlin y aserciones compatibles temporales (no JUnit oficial). Se escribieron dos pruebas instrumentadas de navegación, sin ejecutar. Pendientes Gradle, Compose, accesibilidad, retorno del sistema y aprobación de textos por el titular del proyecto. Avance oficial 59/121; siguiente desarrollo 14.2, La Asamblea (contenido con fuentes). Memoria permanece como último módulo funcional.

## 13.6 — Campus: Cómo llegar (avance, validación pendiente)

- Selector de origen y destino manual con búsqueda de accesos revisados; acceso desde ficha y marcador. Se excluyen edificios proyectados o discrepantes y códigos ambiguos. `accesos.tsv` vinculado al SHA-256 de `senderos.geojson`, con fuente por acceso; no se infieren conexiones por proximidad.
- Cálculo A* fuera del hilo UI y cancelable, línea vectorial local, ajuste de cámara, distancia y aviso de accesibilidad referencial. Sin ruta exterior; una lectura fuera de cobertura solo sugiere la entrada documentada más cercana en línea recta, que el usuario debe confirmar al calcular. No se guarda la coordenada ni se dibuja un tramo externo.
- Dependencia interna `:core:domain` en `:feature:campus`; locks de serialización ajustados provisionalmente con las configuraciones de `:feature:horario`, no regenerados con Gradle. No se añaden bibliotecas nuevas al catálogo.
- **Verificado parcialmente:** cinco pruebas aisladas Kotlin sobre accesos, hash, duplicados, nodos, cobertura y elección de entrada. Pendientes Gradle/JUnit, integración Compose/MapLibre, datos y accesos reales, revisión de campo y tamaños de APK. Avance oficial 59/121; siguiente desarrollo 14.1, Asuntos estudiantiles. Memoria continúa como último módulo funcional.

## 13.5 — Campus: A* peatonal en código común (avance, validación pendiente)

- Motor en `:core:domain/commonMain`, sin APIs de Android, Java ni dependencias nuevas. Cola de prioridad binaria, pesos enteros en milímetros, heurística Haversine escalada por la mínima razón peso/distancia para respetar el redondeo, sentidos del grafo, reconstrucción de nodos y tramos, cancelación cooperativa y resultados explícitos. Las conexiones solo se establecen por ID de nodo; no se infieren entradas a edificios.
- Lector GeoJSON v1 con límite de 8 MiB, validación de coordenadas, cobertura, geometría, peso, conteos, conectividad dirigida y metadatos de procedencia. No certifica accesibilidad ni autenticidad del extracto a partir de los hashes declarados.
- **Verificado parcialmente:** compilación aislada con Kotlin 1.9 y `kotlin.test`, siete pruebas del motor con lanzador temporal (3.456 pares contrastados con Floyd–Warshall); cuatro pruebas del lector con un adaptador temporal para la biblioteca antigua de serialización incluida en el compilador. Se conserva únicamente el código para la API oficial del proyecto, no el adaptador. Las pruebas JUnit/KMP oficiales no se ejecutaron.
- **Pendiente:** Gradle 9.5.0 no disponible, compilación con Kotlin y serialización del catálogo, grafo real revisado, entradas documentadas y pares de edificios reales, medidas de rendimiento y conexión con la UI. El contador oficial permanece en 59/121. Siguiente desarrollo 13.6: «Cómo llegar». Memoria permanece como último módulo funcional.

## 13.4 — Campus: grafo peatonal documentado (avance, validación pendiente)

- Generador offline OSM JSON → GeoJSON RFC 7946 con nodos y segmentos, distancias Haversine, direcciones, atributos de superficie y accesibilidad referencial, procedencia y hashes de las entradas. Conserva identidad de nodos OSM, sin unir cruces por proximidad. Política conservadora de acceso y barreras; no interpreta todas las restricciones complejas.
- Correcciones documentadas por exclusión de tramos, validación de conectividad dirigida y publicación atómica; conserva la salida anterior si falla. Contrato de datos y guía en `content/campus/geo/README.md`. No se añade cartografía ficticia, no se modifica Kotlin ni se empaqueta el grafo en el APK.
- **Verificado parcialmente:** `python3 -m unittest discover -s tools/campus-map -p 'test_grafo_senderos.py' -v`: diez pruebas sintéticas superadas, incluidas intersecciones a distinto nivel, sentidos, restricciones, correcciones y preservación de salida.
- **Pendiente:** extracto OSM real, revisión de caminos y accesos, conectividad de la cobertura definitiva, integración Android y bloqueos Gradle de fases previas. Avance oficial 59/121. Siguiente desarrollo: 13.5, A* en código común. Memoria permanece al final.

## 13.3 — Campus: ubicación puntual (avance, validación pendiente)

- Botón de centrado explícito con permisos aproximado/preciso de Android, únicamente en primer plano. Adaptador nativo `LocationManager`, sin dependencia de Google Play Services; consulta puntual de hasta 20 segundos, cancelable. El permiso BLE heredado se mantiene compatible mediante la eliminación del límite de SDK en el manifiesto de la app; no se solicita permiso de fondo.
- Solo se muestran lecturas recientes (hasta 30 s), válidas, con precisión estimada de hasta 150 m y dentro de la cobertura cartográfica. Estos límites son decisiones editoriales provisionales. Se distingue denegación, proveedor no disponible, falta de señal, imprecisión y fuera de cobertura. No hay rutas ni geolocalización automática al entrar.
- Marcador de ubicación efímero, sin historial, persistencia, sincronización ni transmisión de coordenadas por el módulo. Al salir o pasar a segundo plano se descarta la lectura y se cancela la adquisición. Listado y mapa permanecen utilizables sin permisos. Se agrega dependencia directa de Activity Compose, ya presente en el proyecto; el adaptador queda en feature/campus hasta justificar su extracción a platform/location.
- **Verificado parcialmente:** compilación aislada de la política Kotlin y cinco pruebas con kotlin.test y lanzador temporal; no se ejecutó JUnit. Cubren coordenadas, precisión, antigüedad y límites de cobertura. No comprueban LocationManager, permisos ni Compose.
- **Bloqueado:** `bash gradlew --offline :feature:campus:compileDebugKotlin :app:testFossDebugUnitTest` no inició por `UnknownHostException` en services.gradle.org al descargar Gradle 9.5.0. Pendientes regeneración de locks, manifiesto fusionado, proveedores reales, ciclo de vida en dispositivo, pruebas visuales y cartografía real. Avance oficial 59/121.
- **Siguiente desarrollo:** 13.4, grafo documentado de senderos. Memoria permanece como último módulo funcional; entrega acumulativa desde v2.5.

## 13.2 — Campus: marcadores, agrupación y zonas (avance, validación pendiente)

- Marcadores derivados exclusivamente del catálogo y contenidos dentro de la cobertura PMTiles. Se omiten coordenadas inválidas, ausentes y códigos duplicados; los proyectados y discrepantes se ocultan por defecto. Filtro por categoría y símbolos locales diferenciados.
- Agrupación determinista por cuadrícula Web Mercator de 64 px a zoom entero, con contador gráfico y selección de grupos, incluso cuando coinciden las coordenadas. El resumen permite abrir la ficha o ampliar un grupo. No usa glifos o sprites remotos.
- Capa opcional `campus_zonas` con polígonos A–E y atributo `zona`; si falta no se dibujan límites estimados. La herramienta de empaquetado exige procedencia y licencia de zonas. Se conserva el listado alternativo y la atribución OSM.
- **Verificado parcialmente:** cinco pruebas Kotlin aisladas con kotlin.test y lanzador temporal, sin JUnit; cubren validez, estados, categorías, orden, zoom y solapamientos. No se incluyen datos geográficos sintéticos en el APK.
- **Bloqueado:** `bash gradlew --offline :feature:campus:compileDebugKotlin :app:testFossDebugUnitTest` no inició al descargar Gradle 9.5.0. Pendientes dependencias y locks de 13.1, compilación Android, renderizado, toque real, revisión de polígonos, TalkBack y pruebas de rendimiento. Avance oficial 59/121.
- **Siguiente desarrollo:** 13.3, ubicación bajo permiso explícito. Memoria continúa al final; entrega acumulativa desde v2.5.

## 13.1 — Campus: mapa base y PMTiles (avance, validación pendiente)

- Pestañas Listado/Mapa en la pantalla Campus, manteniendo el estado guardable del listado. MapLibre Native con la versión del catálogo, estilo vectorial local, límites de cámara derivados de la cabecera y restablecimiento de vista; atribución OSM y alternativa accesible en listado. La vista se vincula al ciclo de vida y se destruye al salir. No solicita ubicación ni incorpora marcadores o rutas todavía.
- Se añade el contrato PMTiles v3/MVT, validación de tamaño, cabecera, cobertura local, capas y SHA-256, copia privada verificada y tratamiento explícito de paquete ausente o inválido. No se cargan estilos ni teselas remotas. `tools/campus-map/preparar.py` prepara assets desde un archivo revisado y registra procedencia; el manual `docs/campus/MAPA_OFFLINE.md` describe generación y cierre.
- **Verificado parcialmente:** compilación aislada Kotlin del lector/instalador y seis pruebas ejecutadas con kotlin.test y un lanzador temporal en lugar de JUnit; seis comprobaciones Python con cabeceras y metadatos sintéticos (incluyendo gzip y empaquetado SHA-256). Los ejemplos no contienen teselas reales ni se incluyen en producción.
- **Bloqueado:** `bash gradlew --offline :feature:campus:compileDebugKotlin :app:testFossDebugUnitTest` no inició al intentar obtener Gradle 9.5.0 (`UnknownHostException` en services.gradle.org). Las nuevas dependencias MapLibre y Lifecycle Compose requieren regenerar locks de feature y app; no se fabrican bloqueos. Pendientes generación de cartografía real OSM, compilación Android, pruebas en modo avión y medición de APK por ABI. Sin mapa real no se acredita 13.1; avance oficial 59/121.
- **Siguiente desarrollo:** 13.2, marcadores y agrupación. Memoria continúa como último módulo funcional. Entrega acumulativa desde el plan v2.5.

## 12.3 — Campus: búsqueda FTS4 y filtros (avance, validación pendiente)

- Campo de búsqueda nativo por código, nombre y dependencias, con prefijos y términos combinados. Espera de 250 ms antes de consultar el lector local; se cancelan efectos previos y se distingue carga, error, reintento y ausencia de resultados. Consulta y filtros se guardan al entrar en una ficha. Borrar consulta y restablecer filtros disponibles; el contador anuncia cambios mediante live region.
- Se añade el filtro de solo proyectados/discrepantes cuando se permite mostrarlos. El SQL compara ambos estados, utiliza coincidencia exacta de categorías mediante `instr` y parámetros enlazados. Los términos FTS se entrecomillan para tratarlos como literales, se deduplican y se limita la entrada a 160 caracteres. El normalizador común también elimina marcas diacríticas Unicode descompuestas; regenerar el índice con el catálogo original antes de publicar.
- **Verificado parcialmente:** compilación aislada de los modelos, normalizador, constructor SQL y filtros Kotlin; seis comprobaciones ejecutadas. Cinco consultas emitidas por el constructor Kotlin se ejecutaron contra SQLite FTS4 sintético, verificando prefijos múltiples, zona, categoría exacta, ambos estados y filtros contradictorios. Se añadieron pruebas JUnit y Compose, sin ejecutarlas.
- **Bloqueado:** `bash gradlew --offline :feature:campus:compileDebugKotlin :app:testFossDebugUnitTest :app:compileFossDebugAndroidTestKotlin` no inició por `UnknownHostException` en `services.gradle.org`; Gradle 9.5.0 no disponible. Sin `Univalle/` no se regenera el índice real. Pendientes compilación Android, pruebas visuales, rendimiento y TalkBack. No se acredita la microfase; avance oficial 59/121.
- **Entrega acumulativa:** incluye los archivos nuevos y modificados desde el plan v2.5 hasta 12.3, con las versiones más recientes de cada ruta. Se aplica sobre el ZIP original o una entrega anterior. No incorpora APK ni fuentes originales ausentes.
- **Siguiente desarrollo:** 13.1 (mapa base y teselas offline). Memoria permanece como último módulo funcional.

## 12.2 — Campus: detalle y galería (avance, validación pendiente)

- Las tarjetas abren una ficha nativa Compose; también se accede desde la selección del horario. Se conserva el estado guardable del listado y se puede volver mediante el botón de la ficha o el retroceso de Android.
- Ficha con «Información referencial», estados originales (incluidas discrepancias), descripción, pertenencia, dependencias, nomenclatura, categorías, coordenadas y precisión, y referencias documentales. Los proyectados no muestran fotografías; no se inventan campos faltantes.
- Consulta parametrizada de `fotos_campus` por código y orden por ID; galería de assets WebP, avance y retroceso, contador, ThumbHash durante la carga, lectura fuera del hilo principal, límite de dimensiones y alternativa de miniatura. Los créditos (autor, licencia, fuente, fecha y URL) se mantienen si el archivo no existe. No se hace hotlinking ni se descargan imágenes automáticamente. Enlaces externos HTTP(S) únicamente por acción expresa; no se incorporan dependencias nuevas.
- **Verificado parcialmente:** `kotlinc` compiló el modelo real, `GaleriaCampus.kt` y cinco pruebas con `kotlin.test`, ejecutadas con un lanzador aislado y una anotación temporal en lugar de JUnit. Se verificó la consulta SQL extraída del lector contra el DDL real de fotos con SQLite sintético (14 columnas, orden, selección por código y ausencia). Prueba Compose de abrir ficha, consultar atribución y volver al listado añadida, no ejecutada.
- **Bloqueado:** `bash gradlew --offline :feature:campus:compileDebugKotlin :app:testFossDebugUnitTest :app:compileFossDebugAndroidTestKotlin` no inició: Gradle 9.5.0 ausente y `UnknownHostException` en `services.gradle.org`. Sin fuentes `Univalle/`, falta comprobar imágenes reales, licencias, decodificación y atribuciones en dispositivo; también faltan TalkBack y compilación integral. No se acredita la fase; avance oficial 59/121.
- **Alcance:** no se implementan todavía el mapa, «Cómo llegar» ni la descarga de paquetes opcionales. Se mantiene Memoria al final. Siguiente desarrollo: 12.3, búsqueda FTS y filtros avanzados.

## 12.1 — Campus: listado y categorías (avance, validación pendiente)

- Se reemplaza la pantalla provisional por una lista nativa Compose con tarjetas del sistema de diseño, secciones por zonas A–E, categorías funcionales del modelo, conteo de resultados y estados de carga, ausencia de datos y error con reintento. Se lee el catálogo precargado mediante `LectorDeCampusSqlite` desde la ruta de navegación; no se requiere red ni se generan edificios de ejemplo en producción.
- Los filtros se combinan localmente y por defecto ocultan registros proyectados en cualquiera de las dos fuentes de estado. Si se decide mostrarlos, se distinguen proyecciones y discrepancias. La selección desde horario busca primero el código canónico y luego una nomenclatura anterior única; no selecciona coincidencias ambiguas. Permite limpiar la selección o mostrar un registro excluido por filtros. Se preservan los filtros mediante estado guardable mientras se mantiene la lista.
- Se usa `:core:model` sin incorporar bibliotecas externas nuevas. Se alinea provisionalmente el lockfile de coroutines con `:feature:carrera` y la versión que ya usa el modelo (1.11.0); queda verificar la resolución con Gradle, no se declara regenerado automáticamente.
- **Verificado parcialmente:** `kotlinc` compiló los modelos reales, `CatalogoCampusUi.kt` y seis métodos de pruebas sintéticas; se ejecutaron mediante un lanzador aislado y una anotación temporal, con `kotlin.test` real, sin ejecutar JUnit. Pasaron ocultación, orden, filtros combinados, código canónico, alias único y rechazo de ambigüedades.
- **Bloqueado:** `bash gradlew --offline :feature:campus:compileDebugKotlin :app:testFossDebugUnitTest :app:compileFossDebugAndroidTestKotlin` no pudo iniciar por `UnknownHostException` en `services.gradle.org` (Gradle 9.5.0 ausente). Las nuevas pruebas Compose instrumentadas no se han compilado ni ejecutado; tampoco se ha comprobado TalkBack, la interfaz real o la carga de los assets de `Univalle/`, ausentes en el ZIP. Avance oficial sin cambio: 59/121.
- **Siguiente desarrollo:** 12.2, detalle y galería con atribución. Búsqueda FTS y filtros avanzados en 12.3, mapa y rutas en M13. Memoria sigue como último módulo funcional.

## 11.6 — Campus: inventario de licencias (avance, validación pendiente)

- Auditoría previa a FFmpeg: correspondencia exacta entre archivos y manifiestos, rechazo de registros huérfanos, fotos de edificios desconocidos o proyectados, marcadores de licencia pendientes y enlaces no HTTP(S). Se valida el tipo booleano de panorámica.
- `inventario_licencias.csv` contiene una fila por original, SHA-256 original y derivado, atribución, procedencia y rutas de salida. CSV protegido frente a fórmulas; el catálogo conserva metadatos originales. No hay inferencia de permisos ni descarga automática de fotos.
- Manual `docs/campus/LICENCIAS.md` con estructura de manifiestos, procedimiento de revisión documental y criterios de cierre. Todas las filas generadas requieren revisión documental.
- **Verificado parcialmente:** compilación aislada de `InventarioLicenciasCampus.kt` con el modelo `FotoCampus.kt` y prueba ejecutable Kotlin: siete metadatos inválidos, cuatro URLs inseguras, URL válida, escape CSV, protección de fórmula, persistencia y rechazo de originales duplicados. Python leyó las 13 columnas del CSV sintético correctamente.
- **Pendiente:** compilación y ejecución de la tubería integrada y pruebas JUnit; `bash gradlew --offline :tools:campus-build:check :app:generarCampus` falló al intentar obtener Gradle 9.5.0 (`UnknownHostException`). No hay fuentes reales `Univalle/`, por tanto no se certifican licencias ni cobertura del catálogo. No se cambia el APK ni el avance oficial (59/121).
- **Siguiente desarrollo:** 12.1, lista y categorías del campus. El cierre de M11 exige validar conjuntamente 11.3–11.6 antes de publicación. Memoria sigue al final.

## 11.5 — Campus: editor local del catálogo (avance, validación pendiente)

- Nuevo `tools/catalogo-editor/catalogo.html`, con HTML/CSS/JS offline, búsqueda por código o nombre, filtro de zona, edición de fichas y validación del esquema generado. No existía el HTML previo indicado en el plan; se implementa como herramienta independiente sin módulo Gradle ni dependencias del APK.
- Exporta `correcciones_catalogo.json` (schema 1), con cambios parciales por código y conservación de correcciones anteriores si se importan. El lector Kotlin aplica el parche desde `_fuentes_datos/` antes de generar JSON/SQLite/FTS. Conserva identidad y ambos estados de fuente; no resuelve B6–B12 ni D11. No escribe directamente los archivos de origen ni la base SQLite.
- **Verificado parcialmente:** `node tools/catalogo-editor/catalogo.test.js` y `node --check tools/catalogo-editor/interfaz.js`: validación, edición, serialización, fusión y doce casos de rechazo. Se añadieron pruebas JUnit del lector, aún no ejecutadas.
- **Pendiente:** navegador (la política del entorno bloquea `file://`), Gradle/JUnit (distribución no disponible en las entregas previas), catálogo real `Univalle/`, regeneración y verificación de JSON/SQLite/FTS. No cambia el avance oficial 59/121. Memoria permanece al final. Véase `tools/catalogo-editor/README.md`.

## 11.4 — Campus: base SQLite precargada (avance, validación pendiente)

- Se conserva el esquema de lectura existente y se genera `campus.db` con `user_version=2`, FTS4 (`unicode61` y normalización compartida), índices de zona/estado y fotografías, claves foráneas y rutas de fotos únicas. Se rechazan catálogos vacíos, edificios duplicados, fotos huérfanas y fotos de edificios proyectados según cualquiera de las fuentes de estado.
- Inserción en orden estable, transacción única, comprobaciones de conteos, `foreign_key_check`, `integrity_check` de SQLite y del índice FTS. Publicación atómica del archivo temporal; una generación fallida no sustituye la base previa.
- Se añade `campus.db.sha256` a los assets generados y se registran conteos, tamaño, integridad y huella en el informe. El lector Android utiliza una copia privada identificada por su SHA-256, comprobada al copiarla y abierta en solo lectura; evita conservar por error una versión anterior del mismo tamaño. Si no existe el asset de huella, no usa datos antiguos. Las copias de otras versiones se conservan por ahora para no interrumpir lectores abiertos; su limpieza queda pendiente.
- La tarea de Gradle limpia sus assets de salida si no hay fuentes, en lugar de empaquetar resultados anteriores. Se mantiene la base pública separada de la base privada SQLCipher.
- **Verificado parcialmente:** compilación aislada con `kotlinc` del generador y modelos reales. Pruebas sintéticas con Python/SQLite 3.46.1 ejecutaron el DDL extraído del generador, índices, búsquedas por prefijos y términos, conteos, claves foráneas, rutas únicas, comprobaciones de integridad y comparación binaria de dos bases generadas en orden estable. Esto no sustituye la ejecución del generador mediante JDBC ni pruebas Android.
- **Bloqueado:** `bash gradlew --offline :tools:campus-build:check :core:database:testDebugUnitTest :app:generarCampus` falla antes de ejecutar tareas: Gradle 9.5.0 no está instalado y `services.gradle.org` no resuelve. No se dispone de las fuentes reales del catálogo; las pruebas JUnit nuevas, el empaquetado de assets y el lector Android (actualización y concurrencia) siguen sin ejecutarse. No se cambia el avance oficial (59/121).
- **Próximo paso:** validar conjuntamente 11.3 y 11.4 con fuentes y herramientas reales; después 11.5 (editor de catálogo). Memoria permanece como último módulo funcional.

## 11.3 — Campus: tubería WebP y ThumbHash (avance, validación pendiente)

- Se corrigió el marcador anterior (promedios RGB 4×3) por un codificador del formato ThumbHash, con muestra acotada a 100 px y decodificación ARGB 4×3 compatible con la interfaz anterior. Referencia técnica: https://evanw.github.io/thumbhash/.
- La muestra se obtiene de la miniatura WebP ya generada mediante FFmpeg; no se depende de un lector WebP de ImageIO. Se evita producir hashes vacíos y se admiten imágenes diminutas o panorámicas.
- Compresión en dos tamaños con reintentos de calidad descendente y rechazo explícito si no cabe en los límites (15 KiB / 140 KiB; total 10 MiB). Sin recorte ni ampliación de la foto en los WebP. El manifiesto de imágenes ahora usa `schema: 2` e identifica el formato del marcador; se debe regenerar `campus.db` junto con las imágenes, no reutilizar marcadores previos.
- Se rechazan fotos en registros proyectados en cualquiera de las dos fuentes de estado; se exigen metadatos textuales de licencia y se detectan carpetas duplicadas. Se añadieron pruebas de regresión (incluida entrada WebP y discrepancia de estado).
- **Verificado parcialmente:** compilación aislada de `FotoCampus.kt` con `kotlinc` 1.9.0 y ejecución de 10 casos sintéticos (dimensiones, transparencia, tamaño máximo, decodificación y determinismo), más rechazo de hash inválido. FFmpeg ejecutó conversiones sintéticas PNG→WebP→PNG y produjo muestras de 100×56 y 100×1. Una foto sintética de ruido excedió 140 KiB incluso a calidad 25: debe rechazarse, no falsear el presupuesto.
- **Bloqueado:** `bash gradlew --offline :tools:campus-build:check` no inició: el wrapper intenta descargar Gradle 9.5.0 y recibe `UnknownHostException: services.gradle.org`. Tampoco está incluida la carpeta `Univalle/` ni `content/campus/fuentes/`. No se ejecutaron los nuevos tests JUnit, la generación real de `campus.db`, la comparación WebP/AVIF con fotos reales ni el presupuesto del catálogo completo. No se modificó el APK ni se certifica la microfase como terminada.
- **Próximo paso:** disponer de las fuentes y del entorno Gradle/SDK y FFmpeg; ejecutar `./gradlew :tools:campus-build:check :core:model:check :app:generarCampus`, revisar licencias y tamaños reales y fijar/versionar el encoder para builds reproducibles. Continuar 11.4 después de aprobar 11.3.

## Plan v2.5 — cambio documental (sin microfase completada)

- Se conserva el avance declarado de 59 microfases y la siguiente 11.3.
- Se sustituye el M15 original por M17 Memoria, 32 microfases al final del desarrollo funcional, después de 16.1–16.5. La publicación 7.1 y 16.6 se difiere hasta cerrarlo; se conservan IDs históricos. Total 121 microfases.
- El plan adopta navegación superior horizontal y especificación de diseño Android, zorrito cañero gris editorial/pixel, catálogo y biblioteca, cronologías, rutas, juegos y progreso privado.
- Se adapta a `:feature:historia`, SQLDelight/SQLCipher, kotlin-inject y los sabores existentes. No hay cambios en Kotlin, Gradle, APK ni bases de datos.
- Validación de entrega: estructura de HTML, anclas, conteos y sintaxis JavaScript; Chromium bloqueó la carga local por política del entorno, por lo que la interacción visual no pudo comprobarse. No se ejecutó Gradle ni se certificaron los datos históricos.

## 11.1 y 11.2 — Campus: esquema, migración, inconsistencias e informe

- Modelos canónicos en `:core:model/campus`: `EdificioCampus`, `ZonaCampus`,
  `EstadoEdificio`, `CategoriaCampus`, `UbicacionCampus` y
  `CatalogoEdificiosCampus`, usando `codigo` como identificador único sin
  depender de índices internos.
- Nuevo módulo `:tools:campus-build` (`LectorFuentesCampus`, `AuditorDeCampus` y
  `GenerarCampus`): migra los 131 registros reales de `Univalle/`
  (`_fuentes_datos/datos_edificios.json`, `indice_edificios.csv` y los 131
  `info.txt`) derivando `categorias[]` y generando `edificios.json` más
  `informe_campus.md`.
- El auditor comprueba y reporta explícitamente la divergencia `95/36` en
  JSON/CSV frente a `88/43` en las carpetas (`B6`–`B12`), el hueco `D11` en la
  numeración de la zona D y los 44 registros sin coordenadas.
- **Verificado:** `./gradlew --offline :core:model:check :tools:campus-build:check :arquitectura:check` (`BUILD SUCCESSFUL`: 2 pruebas en `MigradorDeCampusTest` contra el paquete real `Univalle/`, `detekt` y `ktlint`).

```mermaid
flowchart LR
    Src[Univalle: JSON + CSV + 131 info.txt] --> Lector[LectorFuentesCampus]
    Lector --> Json[edificios.json por codigo]
    Lector --> Auditor[AuditorDeCampus]
    Auditor --> Inf[informe_campus.md: 95/36 vs 88/43, D11]
```

## 10.2 — Actualización en sabor `play`

- Nuevo módulo `:platform:updates-play` aislado con `play:app-update` y
  `play:app-update-ktx` (`2.1.0`), `EvaluadorEstadoPlay` y `ActualizadorPlay`
  en modo flexible (`IMMEDIATE` reservado para prioridad crítica >= 4) y
  soporte de «Recordar más tarde».
- Cableado en `:app` con `playImplementation(project(":platform:updates-play"))`
  y `CoordinadorActualizacion` por sabor (`src/foss` y `src/play`), garantizando
  que el sabor `foss` no incluya ninguna dependencia propietaria.
- **Verificado:** `./gradlew :platform:updates-play:check :app:check :app:verificarPresupuesto :app:assembleFossDebug --write-verification-metadata sha256 --write-locks`, reverificación `--offline` de `:platform:updates-play:check :platform:updates-foss:check :arquitectura:check :app:testFossDebugUnitTest :app:testPlayDebugUnitTest` (`BUILD SUCCESSFUL`: 2 pruebas en `ActualizadorPlayTest`, 7 en `:app:testFossDebugUnitTest` y 7 en `:app:testPlayDebugUnitTest`, `detekt`, `ktlint` y `lint`) y presupuesto `foss` sin aumento (`APK foss: 15,22 MB (límite 25 MB)`).

```mermaid
flowchart LR
    App[:app CoordinadorActualizacion] -->|sabor foss| Foss[:platform:updates-foss]
    App -->|sabor play| Play[:platform:updates-play]
    Foss --> Dominio[:core:domain GestorActualizacionesApp]
    Play --> Dominio
```

## 10.1 — Actualización en sabor `foss`

- Dominio puro en `:core:domain/actualizaciones`: `VersionSemantica`,
  `AnalizadorDeVersionFirmada` (`version.json` con URL `https://` estricta,
  SHA-256 del APK, notas, bandera `critica` y vigencia ISO-8601), contrato
  `GestorActualizacionesApp` y `ReglaRecordatorioActualizacion` (posposición de
  7 días por «Recordar más tarde», salvo versión superior o actualización crítica).
- Nuevo módulo `:platform:updates-foss` con `ActualizadorFoss` y
  `SharedPreferencesRecordatorioActualizacion`: consulta `version.json` y
  `version.json.sig` por HTTPS, verifica firma Ed25519 antes de analizar JSON y
  nunca descarga ni autoinstala APKs (abre la página de descarga previa
  confirmación del dominio y SHA-256 esperado).
- Cableado exclusivo al sabor libre (`fossImplementation`) con
  `FabricaActualizador` (`src/foss` y marcador temporal `src/play`) y
  `BannerActualizacionApp` en `:app`.
- **Verificado:** `./gradlew --offline :core:domain:check :platform:updates-foss:check :arquitectura:check :app:check` (`BUILD SUCCESSFUL`: 3 pruebas en `ActualizacionesTest`, 2 en `ActualizadorFossTest`, 7 en `:app:testFossDebugUnitTest`, `detekt`, `ktlint` y `lint`).

```mermaid
flowchart LR
    Version[version.json + .sig] --> Ed[Verifica Ed25519]
    Ed --> Parse[AnalizadorDeVersionFirmada]
    Parse --> Snooze[ReglaRecordatorioActualizacion]
    Snooze -->|Disponible| Banner[BannerActualizacionApp + diálogo SHA-256]
```

## 9.7 — Horarios por paquete firmado

- `LectorDePaqueteHorario` en `:core:domain` ahora expone `sha256` y `version`
  opcionales del manifiesto y exige versión positiva (`>= 1`).
- `GenerarHorario` y el nuevo `FirmadorDeHorario` en `:tools:schedule-build`
  incluyen `"version"` en `manifiesto.json` y añaden el subcomando `firmar`
  reutilizando `ClavesEd25519Jvm` (`:tools:feedctl`) para verificar el SHA-256
  de `bloques.json` y firmar los bytes exactos de `manifiesto.json` en
  `manifiesto.json.sig`.
- `FuenteRemotaFeed` añade `descargarArchivo` y `:core:data` incorpora
  `CacheArchivosHorario`, `OrigenDeHorario` y `SincronizadorDeHorario`:
  verifica firma Ed25519 sobre `manifiesto.json`, comprueba el SHA-256 de
  `bloques.json`, impide retrocesos de versión (`version < previa`) y cae en la
  copia de respaldo incluida en el APK (`LectorDeHorarioAssets`, también validada
  por SHA-256) cuando no hay red ni caché previa.
- Cableado en `:app` (`FeedApp`, `ComponenteApp` y `NavegacionPrincipal`) para
  servir `cargarHorarioConRespaldo` en Carrera y Tareas.
- **Verificado:** `./gradlew --offline :tools:schedule-build:check :core:domain:check :core:network:check :core:data:check :arquitectura:check :app:check` (`BUILD SUCCESSFUL`: 3 pruebas en `:tools:schedule-build`, 6 en `:core:data`, 153 en `:core:domain`, 4 en `:core:network`, 3 en `:arquitectura`, 7 en `:app:testFossDebugUnitTest`, `detekt`, `ktlint` y `lint`) y `:app:verificarPresupuesto :app:assembleFossDebug` (`APK foss: 15,22 MB (límite 25 MB)`).

```mermaid
flowchart LR
    Tool[schedule-build firmar] --> Sig[manifiesto.json + .sig + SHA-256 bloques]
    Sig --> Sync[SincronizadorDeHorario]
    Sync -->|Firma o SHA inválidos| Reject[Descartar y conservar caché]
    Sync -->|Sin red ni caché| Apk[Respaldo APK LectorDeHorarioAssets]
```

## 9.6 — Pantalla de noticias

- Nuevo módulo `:feature:feed` con `EstadoNoticiasFeed`, `ControladorDeFeed`,
  `ModuloNoticiasFeed`, `TarjetaEntradaFeed` y `DialogoAjustesFeed`: tarjeta
  desplegable «Noticias de la U» integrada en `:feature:perfil`
  (`PantallaPerfil`) solo cuando no está en edición.
- Muestra tarjetas con y sin imagen WebP verificada por SHA-256 (respetando la
  opción «solo con Wi-Fi», con atribución obligatoria y confirmación del dominio
  antes de abrir enlaces externos) y un diálogo de preferencias por tipo de
  aviso. En modo sin conexión muestra la última copia válida en caché con
  región viva accesible (`LiveRegionMode.Polite`).
- Cableado en `:app` (`FeedApp`, `ModuloNoticiasDesdeApp`, `ComponenteApp`,
  `AplicacionCampusDigital`, `NavegacionPrincipal`) junto con
  `res/xml/seguridad_red.xml` (`cleartextTrafficPermitted="false"`) y ejecución
  periódica de `TrabajadorFeed` vía WorkManager.
- **Verificado:** `./gradlew --offline :feature:feed:check :feature:perfil:check :core:domain:check :core:data:check :core:network:check :core:security:check :platform:notifications:check :arquitectura:check :app:check` (`BUILD SUCCESSFUL`, 3 pruebas en `ControladorDeFeedTest`, `detekt`, `ktlint` y `lint`), `:feature:feed:assembleDebugAndroidTest` (`ModuloNoticiasFeedTest` compilado para dispositivo/emulador) y `:app:verificarPresupuesto` (APK `foss`: 15,22 MB sobre el límite de 25 MB; copia de pruebas en `docs/CampusDigital-foss-debug.apk`).

```mermaid
flowchart LR
    Perfil[PantallaPerfil] --> Modulo[ModuloNoticiasFeed]
    Modulo --> Controlador[ControladorDeFeed]
    Controlador -->|Sin red| Cache[SincronizadorDeFeed caché]
    Controlador -->|Wi-Fi / red| Red[ClienteHttpFeed HTTPS + Ed25519]
```

## 9.5 — WorkManager y notificaciones del feed

- `AjustesDelFeed` y `RepositorioAjustesFeed` en `:core:model`, respaldados en
  `:core:security` por `AlmacenDeAjustesFeedDataStore` (cifrado con Tink),
  guardan las preferencias por tipo (`noticia`, `notificación`, `alerta`), la
  descarga de imágenes solo por Wi-Fi, el intervalo (acotado entre 6 y 12 h)
  y el historial reciente de identificadores ya notificados.
- `FiltroDeNotificacionesFeed` y `NotificadorDeFeed` en `:platform:notifications`
  crean tres canales separados (`feed_noticias`, `feed_notificaciones`,
  `feed_alertas`), respetan el modo «No molestar» y el permiso de
  notificaciones en Android 13+, y omiten entradas vencidas, deshabilitadas o
  ya notificadas.
- `TrabajadorFeed` y `ProgramadorDeFeed` programan con WorkManager 2.12.0 la
  consulta periódica cada 6–12 horas condicionada a red conectada y batería no
  baja.
- **Verificado:** 23 pruebas en `:core:security` (incluida persistencia cifrada
  en `AlmacenDeAjustesFeedDataStoreTest`) y 6 pruebas en
  `:platform:notifications` (`FiltroDeNotificacionesFeedTest`,
  `ProgramadorDeFeedTest` y `HorasDeRecordatorioTest`), `ktlint`, `detekt` y
  `lint`.

```mermaid
flowchart LR
    Work[ProgramadorDeFeed 6-12 h] -->|Red + batería| Worker[TrabajadorFeed]
    Worker --> Filtro[FiltroDeNotificacionesFeed]
    Filtro -->|Solo nuevas vigentes| Canales[3 canales sin saltar DND]
```

## 9.4 — Cliente del feed: red, ETag y caché

- `ClienteHttpFeed` en `:core:network` descarga por `https://` estricto en
  producción, envía `If-None-Match` (`ETag`), maneja `304 Not Modified` sin
  descargar cuerpo y corta la lectura si supera el límite (256 KB para el feed,
  300 KB para imágenes). El manifiesto de `:core:network` declara `INTERNET` y
  `ACCESS_NETWORK_STATE`.
- Nuevo módulo `:core:data` con `ClavesPublicasFeed` (soporta clave principal y
  clave de respaldo), `CacheArchivosFeed` (escritura atómica y revalidación de
  firma y SHA-256 al leer) y `SincronizadorDeFeed`.
- `SincronizadorDeFeed` verifica la firma Ed25519 sobre los bytes exactos antes
  de analizar el JSON, exige versión estrictamente monótona y descarta todo el
  feed nuevo ante firma inválida conservando intacto el último feed válido en
  caché. Soporta lista de espejos, calcula `nuevasEntradas` y verifica el
  SHA-256 de cada imagen WebP antes de cachearla.
- **Verificado:** 4 pruebas en `:core:network` (incluidas pruebas contra
  servidor HTTP local con `ETag` / 304 y límite de tamaño) y 4 pruebas en
  `:core:data` (firma inválida conserva caché anterior, 304, rotación `k1`→`k2`,
  respaldo por espejos, verificación SHA-256 y permiso de descarga), más
  `ktlint`, `detekt` y `lint` sin errores.

```mermaid
flowchart LR
    Red[ClienteHttpFeed + ETag] -->|304| Cache[CacheArchivosFeed]
    Red -->|200| Firma[ClavesPublicasFeed k1/k2]
    Firma -->|Inválida| Descarte[Descarta y conserva caché]
    Firma -->|Válida| Val[AnalizadorDeFeed]
    Val -->|Versión mayor| Cache
```

## 9.3 — `feedctl`: imágenes, hash y pre-commit

- `ImagenesFeedctl` convierte imágenes a WebP sin metadatos EXIF (`cwebp` o
  `ffmpeg`), ajusta la calidad hasta respetar el tope de 300 KB, lee las
  dimensiones reales (`VP8`, `VP8L`, `VP8X`) y guarda el archivo con su SHA-256
  (`img/<sha256>.webp`).
- `DetectorDeSecretos`, `.gitleaks.toml` y el gancho `.githooks/pre-commit`
  (activado con `git config core.hooksPath .githooks`) rechazan archivos de
  claves privadas (`.key`, `.pem`, `.p12`, `.jks`, `.age`), nombres `*privada*`
  y cabeceras PEM antes del commit.
- `RotacionDeClaves` y [`docs/seguridad/ROTACION_CLAVES.md`](docs/seguridad/ROTACION_CLAVES.md)
  documentan la rotación entre clave principal y clave de respaldo y la
  revocación de emergencia.
- **Verificado:** 10 pruebas JVM en `:tools:feedctl` (incluidas optimización real
  a WebP con `ffmpeg`, lectura de cabeceras WebP, detección de secretos,
  rotación de `kid` y ejecución real del gancho `pre-commit` bloqueando una
  clave privada preparada para commit), `ktlint` y `detekt`.

```mermaid
flowchart LR
    Imagen[PNG / JPG] -->|ImagenesFeedctl| Webp[img/sha256.webp <= 300 KB]
    Clave[privada.key] -->|git add| Hook[.githooks/pre-commit]
    Hook -->|DetectorDeSecretos / gitleaks| Bloqueo[Commit rechazado]
```

## 9.2 — `feedctl`: validar y firmar

- Nuevo módulo CLI JVM `:tools:feedctl` (`FeedctlMain`). Reutiliza
  `AnalizadorDeFeed` del dominio antes de firmar para impedir la publicación
  de documentos con errores de esquema, tamaños excesivos o datos personales.
- `ClavesEd25519Jvm` genera claves Ed25519 con el proveedor estándar de JDK 21
  en formato crudo de 32 bytes (privada con permisos `600`) y firmas RFC 8032
  de 64 bytes en Base64, compatibles byte a byte con `VerificadorEd25519` (Tink)
  en la app.
- `ComandosFeedctl` ofrece `claves`, `validar`, `subir-version`, `firmar` (con
  autoverificación contra clave pública) y `verificar`.
- **Verificado:** 4 pruebas JVM en `:tools:feedctl` (incluyendo el vector
  oficial RFC 8032 sección 7.1 y validación/firmado/rechazo de datos personales)
  y 22 pruebas en `:core:security` (incluyendo verificación cruzada de firma
  JDK Ed25519 con Tink), más `ktlint`, `detekt` y `lint`.

```mermaid
flowchart LR
    Json[feed.json] -->|AnalizadorDeFeed| Valido[Esquema sin PII]
    Valido -->|ClavesEd25519Jvm| Sig[feed.json.sig Base64]
    Sig -->|VerificadorEd25519 Tink| App[Validado en la app]
```

## 9.1 — Esquema del feed y validador

- Se definió el modelo del feed firmado en `:core:domain` (`EsquemaFeed.kt`):
  `SCHEMA_FEED_V1 = 1`, tope de 256 KB para `feed.json`, 300 KB por imagen WebP,
  hasta 200 entradas, tres tipos (`noticia`, `notificacion`, `alerta`) y tres
  niveles (`informativo`, `importante`, `critico`).
- `InstanteUtcIso` analiza fechas ISO-8601 con zona explícita (`Z` o `±HH:MM`)
  en Kotlin multiplataforma puro. `AnalizadorDeFeed` rechaza cargas vacías o
  mayores a 256 KB antes de interpretar el JSON y exige esquema estricto sin
  claves desconocidas.
- `ValidadorDeFeed` verifica monotonicidad respecto a la última versión
  guardada, caducidad (`expira` y `vence`), enlaces solo `https://`, metadatos y
  consistencia de nombre/SHA-256 en imágenes, y la regla de «nunca datos
  personales» (sin correos ni teléfonos en título, resumen ni cuerpo).
- Nuevo módulo `:core:network` con `FuenteRemotaFeed` (contrato con `ETag` y
  `SinCambios` 304) y `DecodificadorFirmaBase64` (exige firma Ed25519 de 64
  bytes).
- **Verificado:** 153 pruebas JVM en `:core:domain` (incluidas 6 negativas y
  positivas de `AnalizadorDeFeedTest` y 2 de `InstanteUtcIsoTest`), 2 pruebas en
  `:core:network` (`DecodificadorFirmaBase64Test`), `ktlint`, `detekt`, `lint` y
  Konsist (`:arquitectura:check`).

```mermaid
flowchart LR
    Bytes[feed.json <= 256 KB] --> Analizador[AnalizadorDeFeed]
    Analizador --> Validador[ValidadorDeFeed]
    Validador -->|Versión monótona, sin PII, vigente| Feed[FeedFirmado]
    Sig[feed.json.sig] --> Base64[DecodificadorFirmaBase64]
```

## 8.5 — BLE: pantallas y vista previa

- Nuevo módulo `:feature:share`. `PantallaBluetooth` coordina los modos Enviar
  y Recibir con `ControladorBluetooth`, solicita en caliente los permisos de
  Bluetooth según la versión de Android y detiene cualquier anuncio o escaneo al
  salir de la pantalla (`DisposableEffect`).
- `SeccionEmisorBle` lista receptores cercanos ordenados por señal, muestra el
  código visual de 6 dígitos en `TarjetaCodigoConfirmacion` y bloquea el envío
  hasta la confirmación explícita.
- `SeccionReceptorBle` mantiene visibilidad por 60 s con cuenta regresiva,
  muestra el código visual y presenta en `VistaPreviaTarjetaRecibida` solo los
  campos recibidos con acciones «Guardar contacto» (genera `.vcf` temporal vía
  `tarjetaDeContacto(DatosDeTarjeta)` y `CompartidorDeTarjeta.abrirContacto`) o
  «Descartar».
- `:feature:perfil` incorpora el botón «Bluetooth cercano» (oculto al editar) y
  `:app` lo enlaza en `NavegacionPrincipal` / `RutaDeBluetooth` con
  `AdaptadorBluetoothAndroid` y `CriptografiaBleTink` desde `ComponenteApp`.
- **Verificado:** 3 pruebas locales de `ControladorBluetoothTest`, 145 en
  `:core:domain`, 21 en `:core:security`, 9 en `:platform:share`, 5 en
  `:platform:bluetooth`, 19 en `:feature:perfil`, 3 de arquitectura (Konsist) y
  7 de `:app:testFossDebugUnitTest`; `ktlint`, `detekt` y `lint` sin errores;
  APK de pruebas instrumentadas de `:feature:share` compilado (`PantallaBluetoothTest`);
  APK `foss` de release en **15,06 MB** (límite: 25 MB). El APK de depuración
  de `docs/CampusDigital-foss-debug.apk` se regeneró (39 699 086 bytes; SHA-256
  `2c7d2b469b0783f9ca82036565cdbbfa5399c1777ed7b79be5950411fc542946`).
- Queda pendiente únicamente la prueba física de intercambio real entre dos
  teléfonos de marcas distintas.

```mermaid
flowchart LR
    Perfil[PantallaPerfil] -->|Bluetooth cercano| Share[PantallaBluetooth]
    Share --> Controlador[ControladorBluetooth]
    Controlador --> Canal[CanalBluetoothTarjeta]
    Controlador -->|Guardar contacto| Vcf[CompartidorDeTarjeta]
```

## 8.4 — BLE en Android

- Nuevo módulo `:platform:bluetooth`. `PermisosBluetooth` separa Android 12+
  (`BLUETOOTH_SCAN` con `neverForLocation`, `BLUETOOTH_ADVERTISE` y
  `BLUETOOTH_CONNECT`) de Android 8.0–11 (`ACCESS_FINE_LOCATION` con
  `maxSdkVersion="30"` solo para escanear; el modo recibir no pide ubicación).
- `ServidorGattBle` anuncia el UUID propio del servicio (`UUID_SERVICIO_BLE`)
  en el paquete principal durante 60 s con cuenta regresiva, expone las
  características GATT de escritura y notificación y conduce `SesionReceptorBle`.
- `EscanerBle` y `ClienteGattBle` descubren teléfonos cercanos con `ScanFilter`
  por UUID, deduplican por dirección MAC ordenando por RSSI, negocian MTU y
  ejecutan el saludo X25519 y el envío fragmentado tras confirmar el código.
- `AdaptadorBluetoothAndroid` verifica soporte BLE, adaptador encendido,
  permisos y ubicación en Android < 12 antes de delegar al servidor o cliente.
- **Verificado:** 5 pruebas unitarias en `:platform:bluetooth` (`PermisosBluetoothTest`
  y `FiltroDescubrimientoBleTest`), `ktlint`, `detekt`, `lint` y compilación
  del APK de pruebas instrumentadas (`AdaptadorBluetoothAndroidTest`). El
  descubrimiento real entre dos teléfonos físicos de marcas distintas queda
  pendiente de la prueba de campo al cerrar 8.5.

```mermaid
flowchart LR
    Adaptador[AdaptadorBluetoothAndroid] -->|Permisos y disponibilidad| Servidor[ServidorGattBle]
    Adaptador -->|Escaneo filtrado| Escaner[EscanerBle]
    Adaptador -->|Conexión y MTU| Cliente[ClienteGattBle]
    Servidor --> Protocolo[SesionReceptorBle]
    Cliente --> Emisor[SesionEmisorBle]
```

## 8.3 — Protocolo BLE (dominio y seguridad)

- Se cerró `DatosDeTarjeta` en `:core:domain` con su codificación binaria `CDT1`,
  validación de longitudes/UTF-8 y filtrado estricto por los interruptores de
  privacidad (`datosDeTarjeta`), junto con las constantes y transcrito del
  protocolo BLE (`PROTOCOLO_BLE_VERSION = 1`, UUID propio de servicio y
  características, `MTU_MINIMO_BLE = 23`, `TIEMPO_VISIBILIDAD_RECEPTOR_SEGUNDOS = 60`).
- `FragmentadorBle` y `ReensambladorBle` dividen y reconstruyen mensajes según
  el MTU negociado con cabecera de 6 bytes (`versión`, `tipo`, `índice`,
  `total`), rechazando versiones no soportadas, fragmentos duplicados,
  inconsistencias entre fragmentos y cargas mayores a 8 192 bytes.
- `SesionEmisorBle` y `SesionReceptorBle` implementan la máquina de estados del
  intercambio: saludo con clave efímera X25519, derivación del código visual de
  6 dígitos, bloqueo del envío/descifrado hasta confirmar el código y borrado
  en memoria de claves efímeras y simétricas al terminar o cerrar.
- `CriptografiaBleTink` en `:core:security` implementa `CriptografiaBle` usando
  Tink (`X25519`, `Hkdf` HMAC-SHA256 ligado al transcrito ordenado y
  `ChaCha20Poly1305` como AEAD).
- **Verificado:** 145 pruebas JVM en `:core:domain` (6 de `DatosDeTarjetaTest`,
  4 de `FragmentacionBleTest` y 4 de `SesionBleTest`), 21 pruebas unitarias en
  `:core:security` (incluidas 4 de `CriptografiaBleTinkTest` con vectores
  RFC 7748 sección 6.1, rechazo de alteraciones AEAD/transcrito y sesión
  completa a MTU mínimo), además de `ktlint`, `detekt`, `lint` y Konsist
  (`:arquitectura:check`), `:platform:share:check` y `:feature:perfil:check`.

```mermaid
flowchart LR
    Emisor[SesionEmisorBle] -->|Saludo X25519 + MTU| Receptor[SesionReceptorBle]
    Receptor -->|Saludo X25519 + MTU| Emisor
    Emisor <-->|Código visual de 6 dígitos| Receptor
    Emisor -->|DatosDeTarjeta cifrados AEAD| Receptor
```

## 8.2 — Tarjeta de contacto y código QR

- `tarjetaDeContacto` genera una vCard 3.0 con el nombre visible, la carrera,
  el correo, el teléfono y los enlaces que tengan el interruptor activo. El
  código y el semestre van en `NOTE`; los campos vacíos se omiten y los
  caracteres especiales se escapan. Las líneas se pliegan a 75 octetos con
  CRLF, como pide RFC 2426.
- El botón «Contacto (.vcf)» escribe `cache/compartir/tarjeta-estudiantil.vcf`
  en UTF-8 y lo comparte con una URI temporal de `FileProvider`
  (`text/x-vcard`). No se guarda en la galería ni se pide almacenamiento.
- «Código QR» dibuja en pantalla la misma vCard con ZXing 3.5.3
  (`ErrorCorrectionLevel.M`, margen de 2 módulos). La imagen se libera al cerrar
  el diálogo y nunca se envía a un servidor. El QR solo contiene los datos
  activados en la tarjeta.
- Pruebas: 6 pruebas JVM de la vCard (privacidad por defecto, campos activados,
  interruptores, escapes, plegado y campos vacíos) y 3 del QR (lectura con
  ZXing, texto vacío y tamaño mínimo); 2 pruebas instrumentadas nuevas para la
  vCard en caché y el QR dibujado en un `Bitmap`, además de las pruebas de
  interfaz de los cuatro botones.
- **Verificado:** 9 pruebas locales de `:platform:share`, 19 de `:feature:perfil`,
  ktlint y detekt de ambos módulos, `:app:assembleFossDebug`, APK de pruebas
  instrumentadas de compartir y APK de release dentro del presupuesto (15,03 MB).
  La lectura del QR con la cámara de otro teléfono queda pendiente de la prueba
  en dispositivo.
- El APK de depuración de `docs/` se regeneró con esta fase (39 459 140 bytes;
  SHA-256 `83958f6398cf3de2f18c2e28e1f2f6cf7d4023e65cfa3cd26acba457ba3c8e3e`).

## 8.1 — Tarjeta PNG y texto

- Nuevo módulo `:platform:share`. Escribe la tarjeta como
  `cache/compartir/tarjeta-estudiantil.png`, la expone con una URI temporal de
  `FileProvider` (`com.campusdigital.compartir`) y construye las intenciones de
  `image/png` y `text/plain`. **No se guarda en la galería**, no pide permisos de
  almacenamiento y no añade el permiso de Internet.
- Perfil captura la tarjeta con `GraphicsLayer` en el momento de pulsar
  «Compartir imagen». La captura incluye solo la tarjeta y su margen, con el
  fondo del tema. «Compartir texto» usa `textoPlanoDeTarjeta`, que respeta los
  interruptores de la tarjeta, omite los campos vacíos y añade el semestre.
- Los botones se ocultan mientras se edita el perfil. `EstadoDeCompartir`
  agrupa las acciones, el estado de carga y el mensaje de error, que se anuncia
  con región activa para lectores de pantalla.
- Pruebas: 5 pruebas JVM del texto compartido (privacidad por defecto, campos
  activados, apellido oculto, líneas vacías y enlaces); 3 pruebas de interfaz
  del perfil (botones y modo edición) y 2 pruebas instrumentadas de compartir
  (PNG en caché con firma de archivo y tipo de las intenciones), compiladas
  para ejecutarse en un dispositivo.
- **Verificado:** 19 pruebas locales de `:feature:perfil`, ktlint y detekt de
  los módulos tocados, `:app:assembleFossDebug`, el APK de pruebas
  instrumentadas de `:platform:share` y el APK de release dentro del
  presupuesto (15,00 MB). La comprobación en Android del selector real queda
  pendiente, igual que el resto de pruebas instrumentadas.
- El APK de depuración de `docs/` se regeneró con esta fase (41 597 016 bytes;
  SHA-256 `76c2e86efa2fb30116133841907e5586ef194a49831e37331a50be8939308a8b`).

## 7.1 — Publicación temprana (preparación)

- Se preparó la documentación de publicación en `docs/publicacion/`: política de
  privacidad, ficha de Play, respuestas de Seguridad de datos, guion y calendario
  de pruebas cerradas, y verificación de los requisitos vigentes (12 testers
  durante 14 días continuos, identidad, registro del paquete, API 36 y AAB).
- La política se publica como página estándar en `docs/privacidad.html`. Perfil
  enlaza esa URL con `URL_POLITICA_DE_PRIVACIDAD`; el enlace se abre en el
  navegador y la app sigue sin declarar el permiso de Internet.
- El sitio público de `docs/` se completa con `index.html` (presentación,
  descarga del APK y estado del proyecto) y `eula.html` (términos de uso). Las
  tres páginas se enlazan entre sí; el EULA reconoce la GPL-3.0-or-later y no
  añade restricciones a sus libertades.
- **Verificado:** ktlint y detekt de `:feature:perfil`, 14 pruebas locales del
  perfil, compilación de la prueba instrumentada del enlace, APK de release
  dentro del presupuesto (15,00 MB) y APK de depuración instalable en `docs/`
  (unos 40 MB por incluir las cuatro ABI y símbolos de depuración).
- **Pendiente para cerrar la fase:** cuenta e identidad del titular, publicación
  HTTPS de la política, icono, gráfico y capturas, clave de carga y AAB firmado,
  alta de 12 testers durante 14 días y solicitud de producción. No se marca como
  completada hasta iniciar las pruebas cerradas.
- **Decisión del 12/12/2026:** la publicación se pospone para el final, después
  de M16. La preparación y los textos quedan guardados para entonces.

## 6.14 — Archivo de tareas y cambio de semestre

- «Tareas» usa el semestre del calendario académico. En enero y julio sigue
  mostrando el semestre anterior; si falta la matrícula vigente, ofrece
  consultar el Archivo en vez de contar tareas de otro periodo.
- «Archivo de tareas» reúne en solo lectura las tareas de semestres anteriores,
  las archivadas y las de asignaturas canceladas o ausentes. Al confirmar el
  archivo de una tarea de un semestre anterior, se eliminan solo los PDF
  revisados. Antes de confirmar se pueden abrir o guardar copias mediante el
  selector del sistema. Se conservan texto, compañeros, enlaces e imágenes.
- La migración 6→7 guarda la presencia de cada asignatura para Tareas sin
  eliminar las filas del historial académico. Reimportar un periodo archiva
  las tareas de las asignaturas ausentes del nuevo tabulado, avisa cuántas
  pasaron a Archivo y conserva sus archivos. Las canceladas se pueden
  archivar a mano.
- Los recordatorios se limitan al semestre vigente. Los datos conservados
  siguen en la base cifrada; la exportación del respaldo corresponde a 16.1.
- **Verificado:** esquema `7.db` y migración 6→7 con SQLDelight; 131 pruebas
  de dominio, 26 de base de datos, 3 de notificaciones, 5 del importador y
  3 de arquitectura (168 locales); ktlint y detekt en los módulos modificados;
  APK de depuración, APK de pruebas instrumentadas y `assembleFossDebug`
  compilados. El APK `foss` pesa 15,00 MB (límite: 25 MB) y se publica en
  [`docs/CampusDigital-foss-debug.apk`](docs/CampusDigital-foss-debug.apk).
- Queda pendiente ejecutar las pruebas instrumentadas en un dispositivo o
  emulador (el AVD local no completó el arranque) y comprobar en Android el
  recordatorio con la app cerrada y tras reiniciar.

```mermaid
flowchart LR
    Reimportar[Reimportar el SIRA] -->|Falta una materia| Archiva[Archivar sus tareas]
    Archiva --> Archivo[Archivo de tareas]
    Semestre[Semestre del calendario] -->|Enero y julio| Anterior[Semestre anterior]
    Anterior --> Archivo
    Archivo -->|Abrir o guardar copia| PDF[PDF revisados]
    PDF -->|Confirmación explícita| Borra[Eliminar solo esos PDF]
    Archivo -->|Conservar| Resto[Texto, imágenes, enlaces y compañeros]
```

## 6.13 — Recordatorios de tareas

- El editor permite elegir ninguno, 3 horas antes, 1 día antes (por defecto)
  o una fecha y hora propias. Las fechas se interpretan en `America/Bogota`.
  En un aviso personalizado, el guardado exige una fecha válida anterior a la
  entrega. La migración 5→6 añade `fecha_recordatorio` a la base cifrada.
- `:platform:notifications` programa una alarma inexacta de Android por
  tarea. Guardar una nueva fecha sustituye la alarma; entregar la tarea o
  elegir «Ninguno» la cancela. Tras reiniciar o actualizar la aplicación se
  reconstruyen los avisos futuros; al dispararse, se consulta de nuevo la
  tarea para descartar avisos obsoletos.
- En Android 13 o posterior, el primer guardado que programa un aviso solicita
  permiso de notificaciones. El aviso usa texto genérico y no incluye título
  ni descripción de la tarea.
- **Verificado:** migración 5→6 con SQLDelight; 130 pruebas de dominio,
  24 de base de datos, 3 de notificaciones y 3 de arquitectura; ktlint y
  detekt en los módulos modificados. Se generaron los APK de depuración y
  de pruebas; el APK `foss` de publicación pesa 14,98 MB (límite: 25 MB).
- Queda pendiente comprobar el aviso con la app cerrada y tras reiniciar
  un dispositivo Android. Las alarmas son inexactas: Android puede demorar
  el aviso, especialmente en reposo.

```mermaid
flowchart LR
    Editor[Editor de tarea] -->|Guardar| Base[(Base cifrada)]
    Base -->|Guardar o reiniciar| Alarma[AlarmManager]
    Alarma --> Receptor[Receptor de recordatorios]
    Receptor -->|Consultar estado y fecha vigentes| Base
    Receptor -->|Si aún corresponde| Aviso[Notificación]
```

## 6.12 — Anexos en pantalla

- `:feature:tasks` gana `SeccionDeAnexos`. El editor de una tarea lista los
  enlaces y las copias con nombre y tamaño; «Agregar enlace» pide una URL
  `https` y un título opcional, y «Adjuntar archivo» abre el selector SAF
  (`OpenDocument`) sin permisos de almacenamiento.
- Los archivos elegidos quedan pendientes en la pantalla y se copian cifrados al
  guardar la tarea. Así también funciona al crear una tarea nueva: el
  identificador se genera una vez y sobrevive a giros y recreaciones. Si una
  copia falla, el editor avisa que la tarea se guardó y permite reintentar sin
  duplicar las copias ya guardadas. Los límites de 10 MB por archivo y 100 MB
  en total siguen en `AlmacenDeAnexosSql`.
- «Abrir» entrega la copia al visor externo mediante `ProveedorDeAnexos` y un
  permiso de lectura temporal. Un enlace muestra su dominio en un diálogo de
  confirmación antes de salir al navegador.
- «Quitar» pide confirmación; en un archivo elimina la copia cifrada y sus
  fragmentos en la misma transacción. Los anexos de una tarea se conservan al
  guardar los demás campos, y la fila de la asignatura marca «Con N compañeros»
  y un clip cuando la tarea tiene anexos.
- **Verificado:** ktlint y detekt de tareas, base de datos y app; 130 pruebas
  de dominio, 23 de base de datos (incluido el reintento de una copia) y 3 de
  arquitectura; APK de depuración y APK de pruebas instrumentadas compilados.
  El APK `foss` de publicación quedó en 14,98 MB (límite: 25 MB).
  Gradle resolvió el grafo offline sin regenerar los lockfiles. Las pruebas de
  interfaz quedan pendientes: el AVD de CampusDigital no completó el arranque,
  ni siquiera con datos temporales.

```mermaid
flowchart LR
    Tarea[PantallaTarea] -->|SAF| Pendiente[Archivo pendiente]
    Pendiente -->|Guardar| Copia[(Copia cifrada)]
    Tarea -->|Enlace| Dominio[Diálogo con dominio]
    Tarea -->|Abrir PDF| Visor[Visor externo]
```

## 6.11 — Detalle y edición de tareas

- `:feature:tasks` gana `PantallaTarea`, que crea una tarea nueva o edita una
  existente con título (120 caracteres), descripción (4 000), fecha y hora de
  entrega, tipo, prioridad, modalidad, estado, compañeros, peso y nota. El peso
  y la nota quedan como informativos: no alteran el promedio del SIRA.
- La fecha llega con el día actual y las 23:59 (America/Bogota); el recordatorio
  por defecto es un día antes. «Iniciar», «Marcar entregada» y «Reabrir»
  reutilizan `TransicionesDeTarea`, y el guardado usa `ValidadorDeTarea` y la
  transacción de `RepositorioDeTareasSql`.
- Nuevo módulo `:platform:contacts`. `rememberSelectorDeContacto` abre el
  selector del sistema (`PickContact`) sin pedir `READ_CONTACTS` y lee nombre,
  teléfono y correo con el permiso temporal del URI elegido. Un fallo de lectura
  solo muestra un aviso; cancelar no cambia nada.
- Las rutas `nuevaTarea` y `editarTarea` llevan periodo, programa, código, grupo
  e identificador, así que el editor sobrevive a giros y recreaciones. Al volver
  se recarga la asignatura para reflejar el alta o el cambio.
- Al editar se conservan los anexos y el recordatorio existentes; una tarea
  archivada sigue siendo de solo lectura.
- **Verificado:** 130 pruebas de dominio, 23 de base de datos, 3 de arquitectura;
  ktlint y detekt de modelo, dominio, tareas, contactos y app; APK de depuración
  (14,96 MB de un máximo de 25 MB) y `androidTest` compilados. Tres pruebas
  instrumentadas nuevas (valores por defecto, edición y entregar/reabrir) no se
  ejecutaron por falta de dispositivo.

```mermaid
flowchart LR
    Asignatura[PantallaAsignatura] -->|Nueva tarea| Editor[PantallaTarea]
    Asignatura -->|Tarea existente| Editor
    Editor -->|Guardar| Repo[RepositorioDeTareasSql]
    Editor -->|Compañero| Contactos[Selector del sistema]
```

## 6.10 — Pantalla de asignatura

- `:feature:tasks` gana `PantallaAsignatura`. Cada tarjeta de la lista del
  semestre abre la asignatura con periodo, programa, créditos, estado y nota.
- El horario se cruza con la matrícula mediante `EmparejadorDeHorario` y muestra
  la próxima clase, cada bloque con día, horas y espacio, y el atajo «Ir al
  edificio» cuando la fuente trae edificio. Una asignatura ausente del JSON y
  otra sin horario fijo tienen mensajes propios.
- Las prácticas de ocho horas o más se etiquetan como «Práctica de día
  completo»; los bloques sin edificio ni aula, como «Sin espacio (por
  asignar)».
- Las tareas se consultan por asignatura (`porAsignatura`) y se agrupan en
  activas y entregadas. Las vencidas se marcan en rojo; una asignatura cancelada
  queda en solo lectura.
- La ruta lleva periodo, programa, código y grupo, así que la pantalla se
  recupera al girar o recrear la actividad. `Reloj` vuelve a fijar «ahora».
- **Verificado:** 130 pruebas de dominio, 23 de base de datos, 3 de arquitectura;
  ktlint y detekt de modelo, dominio, tareas, carrera y app; APK de depuración y
  `androidTest` compilados. Tres pruebas instrumentadas nuevas (horario y tareas
  agrupadas, asignatura sin horario y práctica de día completo) no se ejecutaron
  por falta de dispositivo.

```mermaid
flowchart LR
    Semestre[PantallaTareas] --> Asignatura[PantallaAsignatura]
    Asignatura --> Info[Información]
    Asignatura --> Horario[Bloques · Ir al edificio]
    Asignatura --> Tareas[Activas / entregadas]
```

## 6.9 — Pantalla de tareas del semestre

- Nuevo módulo `:feature:tasks` con `PantallaTareas`. Carga el historial, abre
  el último periodo y muestra periodo, semestre, programa y dos indicadores:
  materias matriculadas (solo `CURSADA`, nunca canceladas) y tareas activas.
  Las vencidas sin entregar se avisan aparte.
- La lista es perezosa y tiene una tarjeta por asignatura con su próxima clase
  (día, hora y espacio) y su próximo vencimiento. `ProximaClase` calcula el
  bloque en el dominio: una clase de hoy ya pasada salta a la semana siguiente.
- `Reloj` y `MomentoLocal` separan el reloj del sistema de las reglas. La app
  usa America/Bogota; las pruebas, un instante fijo.
- El botón «Tareas» del encabezado de Carrera abre la ruta nueva y la flecha
  vuelve al historial. Sin matrícula, sin materias activas o con error de carga
  hay un estado vacío con reintento.
- **Verificado:** 130 pruebas de dominio (5 nuevas de `ProximaClase`), 23 de
  base de datos, 3 de arquitectura; ktlint y detekt de modelo, dominio, tareas,
  carrera y app; APK de depuración y `androidTest` compilados. Las pruebas
  instrumentadas de la pantalla (15 asignaturas y estado vacío) no se
  ejecutaron en Android por falta de dispositivo.

```mermaid
flowchart LR
    Carrera[Carrera · botón Tareas] --> Pantalla[PantallaTareas]
    Pantalla --> Historial[historial]
    Pantalla --> Tareas[porSemestre]
    Pantalla --> Horario[EmparejadorDeHorario]
    Horario --> Proxima[ProximaClase]
```

## 6.8 — Anexos cifrados y enlaces

- La migración 4 → 5 incorpora `archivo_anexo` y `fragmento_de_anexo`. La copia
  vive en la misma base SQLCipher que la tarea, en bloques de 256 KB; los
  metadatos del anexo la referencian con `archivo_id`. La clave sigue viniendo
  de `:core:security` y nunca se escribe en claro. Borrar la tarea elimina sus
  fragmentos, sus metadatos y la referencia en cascada.
- El selector usa SAF (`ACTION_OPEN_DOCUMENT`) sin pedir permisos de
  almacenamiento. La lectura corta en 10 MB aunque el proveedor declare otro
  tamaño y detecta PDF o imagen por la firma de los bytes, no por el MIME.
- La cuota de 100 MB se comprueba dentro de la transacción; borrar una copia
  libera espacio. Los enlaces pasan por `ValidadorDeUrl`: solo `https` con
  dominio con punto, y la interfaz recibe el dominio antes de abrirlos.
- `ProveedorDeAnexos` sirve la copia como `content://…/<id>` con
  `FLAG_GRANT_READ_URI_PERMISSION`. El descriptor lee por tramos desde
  SQLCipher, sin crear un archivo temporal en claro.
- **Verificado:** 23 pruebas de base de datos (2 nuevas), 125 de dominio, 3 de
  arquitectura; ktlint y detekt de modelo, dominio, base de datos, archivos y
  app; verificación de la migración; APK de depuración y `androidTest`
  compilados. Las pruebas instrumentadas de SQLCipher se compilan, pero no se
  ejecutaron en Android por falta de dispositivo.

```mermaid
flowchart LR
    SAF[Selector SAF] --> Lector[leerAnexoSaf]
    Lector --> Copia[AlmacenDeAnexosSql]
    Copia --> Base[(SQLCipher)]
    Base --> Proveedor[ProveedorDeAnexos]
    Proveedor --> Visor[Visor externo]
```

## 6.7 — Persistencia cifrada de tareas

- La migración 3 → 4 añade las tablas de tareas, compañeros y metadatos de
  anexos a la base SQLCipher existente. La clave de cada tarea apunta a la
  asignatura exacta de la matrícula, incluido el programa.
- `RepositorioDeTareasSql` consulta por semestre o por asignatura y guarda
  cada tarea con sus listas en una transacción. Borrar una tarea elimina sus
  registros dependientes en cascada; archivarla conserva sus datos en solo lectura.
- Reimportar el tabulado conserva las tareas. Si se cancela una asignatura,
  sus tareas se pueden consultar y archivar. La copia y el borrado de los
  archivos adjuntos en almacenamiento privado corresponden a 6.8 y 6.14.
- **Verificado:** 21 pruebas de base de datos (4 nuevas), 3 de arquitectura,
  ktlint y detekt de modelo y base de datos, y verificación del esquema con
  `:core:database:verifyDebugCampusDigitalBaseMigration`. Compilan los APK
  foss y play de depuración y las pruebas instrumentadas de la base, que no
  se ejecutaron en Android.

```mermaid
classDiagram
    RepositorioDeTareasSql ..|> RepositorioDeTareas
    RepositorioDeTareasSql --> CampusDigitalBase
    CampusDigitalBase --> TareasQueries
    AsignaturaCursada "1" <-- "*" Tarea
    Tarea "1" *-- "*" Companero
    Tarea "1" *-- "*" Anexo
```

## 6.6 — Dominio de tareas

- Nuevo paquete `:core:model/academico/tareas` con `Tarea`, `Compañero` y
  `Anexo`, más los enums de estado (pendiente, en curso, entregada), prioridad,
  tipo, modalidad, recordatorio y clase de anexo.
- La tarea cuelga de la matrícula por **periodo + código + grupo**, no del
  nombre. Las fechas son ISO-8601 locales (`AAAA-MM-DDTHH:MM`); la hora por
  defecto es 23:59 y `FechaHoraIso` rechaza fechas imposibles como el 30 de
  febrero.
- `TareasDelSemestre` separa activas, vencidas, entregadas, archivadas, de
  asignatura cancelada y sin asignatura. Las activas se ordenan por fecha y el
  «próximo vencimiento» ignora entregadas, canceladas y archivadas. Una vencida
  sin entregar sigue contando como activa.
- `TransicionesDeTarea` permite iniciar, marcar entregada (guardando la fecha
  real) y reabrir (borrando esa fecha). Una tarea archivada queda en solo
  lectura.
- `ValidadorDeTarea` aplica los límites del plan: título de 120 caracteres,
  descripción de 4 000, hasta 10 compañeros, peso 0–100, nota 0,0–5,0, anexos
  de 10 MB (100 MB en total) y enlaces solo `https`. Reutiliza los validadores
  de teléfono, correo y URL del perfil.
- **Verificado:** 125 pruebas de dominio en verde (24 nuevas) y ktlint/detekt
  de `:core:model` y `:core:domain`. Las pantallas de Tareas todavía no existen;
  llegan en las fases 6.9 a 6.12.

## 6.5 — Casos especiales y «Ir al edificio»

- El dominio reconoce las prácticas de día completo (tipo `PRACTICA` y ocho
  horas o más) y los bloques sin edificio ni aula. La pantalla los distingue
  con «Práctica de día completo · …» y «Sin espacio (por asignar)» en lugar de
  mezclarlos con una clase normal.
- «Sin horario fijo» y «Sin horario en la fuente» pasan a tarjetas propias, cada
  una con la acción «Agregar bloque manual».
- El horario manual de respaldo se guarda cifrado en el DataStore de
  preferencias mediante `RepositorioDeHorarioManual` y
  `AlmacenDeHorarioManualDataStore` (AEAD, una entrada por bloque). Se suma al
  paquete del periodo sin reemplazarlo, se marca «Manual» y se puede quitar.
- «Ir al edificio» navega a **Campus** con el código elegido. La ficha y el mapa
  llegarán en las fases 11 a 13; hasta entonces la pantalla confirma el edificio.
- **Verificado:** 101 pruebas de dominio (2 nuevas) y 17 de seguridad (4 nuevas)
  en verde, junto con ktlint y detekt de los módulos tocados. Compilan los APK de
  depuración —con el paquete `II-2026`— y la prueba de interfaz del horario. La
  prueba de interfaz no se ejecutó por falta de emulador.

## 6.4 — Pantalla de horario

- Nuevo módulo `:feature:horario`. Reemplaza el marcador «Ver horario» del
  pensum por un módulo desplegable con el horario real del periodo.
- `LectorDePaqueteHorario` (dominio) lee la tabla normalizada y el manifiesto
  del build; `LectorDeHorarioAssets` los abre desde `assets/horarios/<periodo>/`
  sin red. Si el periodo no tiene paquete, la pantalla mantiene el aviso y el
  enlace al SIRA.
- Columnas por día con desplazamiento horizontal, una cápsula por bloque en
  orden de hora de inicio, color estable por asignatura y resalto de choques
  con el color de error del tema. Debajo se listan «Sin horario fijo» y «Sin
  horario en la fuente».
- **Verificado:** pruebas del lector de paquetes (99 pruebas de dominio en
  total), ktlint y detekt de dominio, carrera y horario; compilan los APK de
  depuración y la prueba de interfaz del horario. Los APK incluyen el paquete
  `II-2026`. La prueba de interfaz no se ejecutó por falta de emulador.

## 6.3 — Emparejamiento del horario y choques

- El dominio cruza las asignaturas no canceladas de la matrícula con los
  bloques del mismo periodo por la unión código + grupo. La coincidencia
  exacta gana; si el JSON trae sufijo M o C y la matrícula no, se compara la
  base numérica, pero una base con dos sufijos distintos no se une.
- Las asignaturas se separan en tres grupos: con horario, solo con filas
  «sin horario fijo» y ausentes de la fuente (el JSON puede estar incompleto).
- Los choques se detectan por cruce real de horas en el mismo día; dos
  bloques que solo comparten el borde (7–9 y 9–11) no chocan. Las sesiones de
  una misma asignatura y grupo no cuentan como choque.
- Un horario vacío devuelve `horario_vacio` y uno de otro periodo devuelve
  `horario_otro_periodo` sin intentar emparejar.
- **Verificado:** 10 pruebas nuevas de dominio (96 en total) en verde, junto
  con ktlint y detekt del módulo.

## 6.2 — Generación del paquete de horarios

- `:app:generarHorario` reutiliza el parser del SIRA, valida los códigos y
  grupos, y rechaza claves de bloque repetidas (código, grupo, día e inicio).
- El paquete contiene una tabla ordenada y un manifiesto con el periodo
  completo, la versión del esquema, los recuentos y el SHA-256 de la tabla.
  Los APK foss y play toman el paquete generado como respaldo local.
- La exportación original de horarios queda en `tools/schedule-build/datos`
  como entrada reproducible del build.
- **Verificado:** los APK de depuración contienen los mismos bytes de la
  tabla y el manifiesto generados. El hash coincide y el informe registra
  98 filas, 41 asignaturas, 70 grupos y 7 edificios. Las pruebas de la
  herramienta verifican el resultado reproducible y el rechazo de claves
  inválidas y repetidas.

## 6.1 — Parser del JSON de horarios del SIRA

- El dominio lee el JSON plano del SIRA sin perder el cero inicial de los
  grupos. Normaliza los textos a NFC, admite claves sin tilde y reutiliza el
  analizador del periodo del tabulado.
- Cada fila se convierte en un bloque de aula, de práctica (8 horas o más)
  o sin horario fijo. El parser separa edificio y aula por el primer guion
  e indica el número de fila si encuentra un campo inválido u otro periodo.
- **Verificado con `Horarios_SIRA.json`:** 98 bloques, 45 de práctica y 3
  sin horario fijo, con 41 asignaturas, 70 pares código–grupo y 7 edificios.
  Pasaron también las pruebas JVM del dominio, detekt y ktlint de dominio
  y modelo y la compilación de ambos APK de depuración.

## 5.4 — Pantalla y gráfica de métricas

- Carrera incorpora la pestaña **Métricas** con promedio acumulado ponderado,
  créditos matriculados, aprobados y cancelados, estímulos, mejor y peor
  semestre.
- La gráfica muestra una barra por periodo en una escala común de 0 a 5,
  con el promedio en texto. Un semestre sin notas figura «Sin calificar» y
  queda fuera de las comparaciones; una nota real de cero sí cuenta.
- **Verificado:** compilación del APK foss de depuración, detekt y ktlint de
  dominio y Carrera, y `:core:domain:jvmTest`, incluyendo la diferencia
  entre un periodo sin notas y uno con cero.

## 5.3 — Carrusel del historial en Pensum

- Carrera abre el historial en el último periodo importado. Se puede cambiar
  de periodo deslizando o con los botones anterior y siguiente.
- Cada periodo muestra el programa, las asignaturas matriculadas, los
  créditos y el promedio recalculados, y el puesto del estímulo si existe.
  Las tarjetas distinguen cancelaciones y notas pendientes.
- La lectura de SQLDelight reúne los periodos y sus asignaturas en una
  transacción, sin mezclar programas ni cambiar el esquema. Horario muestra
  el enlace al SIRA con una confirmación que indica el dominio de destino.
- **Verificado:** compilación del APK foss de depuración, detekt y ktlint de
  los módulos modificados y pruebas de base de datos. La prueba nueva comprueba
  el orden de los periodos y la separación de programas.

## 5.2 — Promedios y créditos del historial

- El dominio calcula créditos matriculados, aprobados y cancelados, y el
  promedio ponderado por créditos para un semestre o todo el historial.
- Las cancelaciones, las notas pendientes y las asignaturas sin créditos no
  pesan en el promedio. Si no hay notas válidas con peso, no hay promedio.
  El resultado se trunca a dos decimales y el umbral de aprobación es
  configurable (3,0 por defecto).
- El importador usa el mismo cálculo para contrastar los resúmenes del SIRA.
- **Verificado:** `:core:domain:ktlintCheck`, `:core:domain:detekt` y
  `:core:domain:jvmTest`. El tabulado anonimizado reproduce 4,82 y 3,86
  por semestre, 4,41 acumulado y 35 créditos aprobados.

## 5.1 — Cálculo del semestre actual

**Fecha:** 10 de diciembre de 2026

- `SemestreActual` (en `:core:domain`) separa los dos conceptos de la sección
  8.4: `conInformacion` cuenta los periodos distintos del historial y
  `calcular` ubica una fecha del calendario desde el primer periodo, aunque
  falten semestres en los datos.
- La primera mitad va de febrero a junio y la segunda de agosto a diciembre.
  Durante los recesos se conserva el semestre anterior: enero sigue siendo la
  segunda mitad del año pasado y julio la primera mitad del año en curso. La
  fecha se expresa con `MesAcademico`, sin leer el reloj desde el dominio.
- **Verificado:** `:core:domain:jvmTest` en verde con los ejemplos del plan
  (I-2025 → diciembre de 2026 da 4; II-2025 → diciembre de 2026 da 3) y una
  prueba de propiedad sobre meses aleatorios que exige que el semestre no
  retroceda ni salte más de uno.

## Corrección — Proveedor de clave de la base (2.3)

**Fecha:** 9 de diciembre de 2026

- La fase 2.3 estaba documentada, pero faltaban en el repositorio
  `ProveedorDeClave` y `ProveedorDeClaveKeystore`; por eso `./gradlew check` y
  `:app:assembleDebug` fallaban al compilar `:core:database` y el grafo de
  dependencias.
- Se recuperan en `:core:security/claves`. La clave de SQLCipher son 32 bytes
  aleatorios, se envuelven con AES-256-GCM usando una clave no exportable del
  Android Keystore y en las preferencias solo queda IV + texto cifrado.
  `olvidarClave()` borra el valor y la entrada del Keystore.
- Si el Keystore invalida la clave o el archivo se corrompe, se genera un par
  nuevo en lugar de dejar la app sin base.
- Se añade `ProveedorDeClaveKeystoreTest` (instrumentada): la clave sobrevive
  entre instancias y `olvidarClave()` produce otra distinta.
- **Verificado:** `./gradlew check` y `./gradlew clean :app:assembleDebug` en
  verde. La prueba del Keystore solo se compila: falta emulador o dispositivo.

## 4.9 — Importación del SIRA y guardado transaccional

**Fecha:** 10 de diciembre de 2026

- **Importar datos** abre el selector de Android (SAF). El archivo se lee con
  permiso temporal y el flujo cierra el archivo al terminar. La vista previa
  conserva el resultado analizado en memoria hasta confirmar o cancelar.
- Se confirma el nombre del perfil sin inferir el orden de los apellidos.
  Si no se pudo leer el programa, se puede completar en la vista previa.
  Las diferencias entre las filas y el resumen impreso generan avisos.
- Perfil, programa, matrículas y asignaturas se guardan en una sola
  transacción cifrada. Las correcciones confirmadas conservan su marca de
  edición y el FAB consulta el estado de importación al volver a abrir la app.
- **Verificado:** el golden anonimizado reproduce los 3 periodos, 27 filas y
  10 cancelaciones del plan; se probaron 200 variantes de texto corrupto. La
  prueba de transacción fuerza un fallo al guardar la segunda asignatura y
  comprueba que se revierten el perfil y el historial.
- Se generaron los APK de depuración y los APK de pruebas instrumentadas del
  lector PDF y del importador. El APK foss de publicación quedó en 14,62 MB
  de un máximo de 25 MB. La prueba completa de importación en un dispositivo
  sigue pendiente.

## 4.8 — Vista previa editable

**Fecha:** 9 de diciembre de 2026

- Nuevo módulo `:feature:importer`. `PantallaVistaPrevia` muestra las
  asignaturas analizadas por periodo, el resumen del SIRA y las advertencias;
  cada fila permite corregir nombre, créditos y nota.
- `ViewModelVistaPrevia` valida con `ValidadorDeImportacion` y convierte las
  advertencias en avisos que no bloquean: solo un fallo estructural de la tabla
  o del repositorio deja la pantalla sin guardar.
- Cada campo tocado marca la fila con `editadoManual`, de modo que la
  reimportación de la fase 4.7 la respete. Guardar delega en
  `RepositorioAcademico.importar`, que ya usa la fusión idempotente.
- `FilaEditable` conserva el texto tal como se escribe y lo convierte al modelo
  de dominio al confirmar; una nota vacía deja la asignatura sin calificar.
- **Verificado:** cuatro pruebas JVM del ViewModel —una advertencia no impide
  guardar, editar marca la fila y conserva los valores, un fallo del
  repositorio no pierde las filas y borrar la nota la deja sin calificar— y dos
  pruebas de interfaz que se ejecutarán en dispositivo. `./gradlew check`,
  `:app:assembleDebug` y `:app:verificarPresupuesto` en verde.

## 4.7 — Validador y fusión idempotente

**Fecha:** 9 de diciembre de 2026

- `ClaveDeAsignatura` fija la identidad periodo + código + grupo. La
  `FusionDeTabulado` inserta lo nuevo, actualiza lo que cambió y cuenta lo que
  quedó igual; reimportar dos veces el mismo PDF produce la misma lista.
- `AsignaturaCursada` incorpora `editadoManual`. La fusión conserva las filas
  marcadas y las que ya no aparecen en el PDF.
- `ValidadorDeImportacion` acumula advertencias sin abortar: descarta claves
  repetidas y avisa de notas, créditos, fechas o promedios fuera de rango. Solo
  falla si la tabla no tiene ningún periodo.
- `RepositorioAcademico` (interfaz en `:core:domain`) y
  `RepositorioAcademicoSql` guardan periodos, programa, matrícula y asignaturas
  en una transacción. La implementación se suma a `:core:database`, donde ya
  vive `RepositorioDePerfilSql`; `:core:data` todavía no existe como módulo.
- El esquema pasa a la versión 3: `editado_manual` en `asignatura_cursada` y
  `estimulo_puesto` en `matricula` (el estímulo del SIRA es del periodo). La
  migración 2→3 se prueba contra el `2.db` guardado y conserva los datos.
- **Verificado:** dos importaciones del tabulado de prueba dejan 2 filas y 0 nuevas en la
  segunda; una fila editada a mano conserva su nombre tras reimportar; las
  sumas de control y el estímulo se leen de vuelta. `:core:domain:jvmTest`,
  `:core:database:test` y `:core:database:verifyDebugCampusDigitalBaseMigration`
  en verde, con **12 pruebas nuevas**. `./gradlew check`, `:app:assembleDebug`
  y `:app:verificarPresupuesto` en verde.

## 4.6 — Cancelaciones, estímulo y sumas de control

**Fecha:** 9 de diciembre de 2026

- `AnalizadorDeTabla` asocia cada fecha de cancelación a la fila cuya altura
  está más cerca. La etiqueta `CANCELACIÓN:` se usa como contexto: una fecha
  bajo `REACTIVACIÓN:` no marca la asignatura como cancelada. La fecha se
  guarda en ISO (`AAAA-MM-DD`) y el estado pasa a `CANCELADA`.
- Los rótulos del encabezado se acumulan por página antes de fijar las
  columnas: el SIRA parte `CANCELACIÓN/` y `REACTIVACIÓN` en líneas distintas
  del encabezado principal.
- `AnalizadorDeResumen` lee el bloque «Resumen de Finalización por periodo»:
  créditos matriculados, aprobados y acumulados, promedio semestral y estímulo
  con su puesto. Tolera que el promedio aparezca antes o después de su
  etiqueta y que el acento de `ESTíMULOS` venga roto.
- `TablaDePeriodo` incorpora el resumen del periodo y `TablaDeTabulado` guarda
  el promedio acumulado del estudiante. La vista previa podrá comparar estos
  valores con los recalculados.
- **Verificado:** golden del tabulado real anonimizado: 10 canceladas (4, 0 y
  6 por periodo), créditos matriculados 20/15/14, aprobados 20/15/0,
  acumulados 20/35/35, promedios semestrales 4.82/3.86/vacío, acumulado 4.41 y
  estímulo con puesto 1 en el primer periodo. `:core:domain:jvmTest` en verde
  con **7 pruebas nuevas** (57 en total); `./gradlew check`,
  `:app:assembleDebug` y `:app:verificarPresupuesto` (14,32 MB) en verde.

## 4.5 — Tabla de asignaturas por geometría

**Fecha:** 9 de diciembre de 2026

- `platform/pdf` añade a cada bloque de texto la lista de palabras con su caja
  (`FragmentoDeTexto`). `:core:domain` la convierte en `LineaDeTabulado` para
  que el analizador no dependa de los espacios del texto plano.
- `AnalizadorDeTabla` ancla las columnas por la `x` de los encabezados, toma
  como fila cada línea con código y grupo, y une los nombres de varias líneas
  buscando la fila más cercana por altura. Si una página no repite el
  encabezado, reutiliza las columnas de la última página.
- El fixture golden se copió de las coordenadas reales del PDF y se anonimizó:
  los códigos de asignatura se renumeraron, pero se conservaron las columnas,
  los saltos de línea y los valores académicos.
- **Verificado:** 3 periodos y **27 filas** (12, 5 y 10), con nombres de dos
  líneas completos, sin advertencias y sin confundir el encabezado ni los
  resúmenes con filas de asignaturas.

## 4.4 — Estudiante, programa y correo

**Fecha:** 9 de diciembre de 2026

- `:core:domain` incorpora `AnalizadorDeEncabezado`, que lee el bloque del
  estudiante del tabulado: código, nombre, programa y correo institucional.
- El programa se interpreta con las **cuatro partes** reales del SIRA
  (`2724-00-NOC-TECNOLOGÍA EN DESARROLLO DE SOFTWARE`): se guardan código,
  jornada y nombre, y la segunda parte (`00`) no se conserva porque no
  identifica al programa. El nombre se une con la línea siguiente cuando salta
  de renglón.
- El nombre del estudiante llega en mayúsculas y con apellidos primero; se
  normaliza a formato de título (`Pérez Gómez Ana María`) y se respetan las
  partículas (`de`, `la`, `y`…). El orden del SIRA no se altera: la decisión de
  reordenar sigue abierta (anexo 15.6) y la vista previa lo confirmará.
- **Minimización de datos:** el documento de identidad que aparece junto al
  nombre se ignora por completo; no hay campo para guardarlo ni se copia al
  resultado.
- Tolerancia: si falta el programa o el correo, el análisis no aborta; devuelve
  el encabezado con una `AdvertenciaDeImportacion` (`programa_ilegible`,
  `correo_ilegible`). Solo la ausencia del estudiante produce un fallo
  (`estudiante_ilegible`).
- **Verificado:** `:core:domain:jvmTest` en verde con **6 pruebas nuevas** (45
  en total); `:core:domain:ktlintCheck` y `:core:domain:detekt` en verde.

## 4.3 — Periodo académico y filtro de página

**Fecha:** 9 de diciembre de 2026

- `:core:domain` incorpora `AnalizadorDePeriodo`, que lee el rango que imprime
  el SIRA (`AGOSTO/2025 - DICIEMBRE/2025`) aunque venga dentro de una línea con
  más texto. Devuelve un `PeriodoAcademico` con su clave corta (`II-2025`).
- El rango se valida: meses conocidos, años entre 1900 y 2100 y fin posterior
  al inicio. Los fallos usan códigos estables (`periodo_ilegible`,
  `periodo_anio_invalido` y `periodo_invertido`).
- `FiltroDePagina` retira las líneas que añade el navegador al imprimir: fecha
  y hora, URL, numeración (`1 / 2`, `Página 1 de 2`) y marcas como
  «Impreso el». También elimina el título repetido al inicio de varias páginas,
  sin tocar el contenido del tabulado.
- Ambos componentes son independientes del lector de PDF para poder reutilizar
  el periodo en los horarios (fase 9.7).
- **Verificado:** `:core:domain:jvmTest` en verde con **8 pruebas nuevas** (4 del
  analizador y 4 del filtro), además de `ktlintCheck` y `detekt` del módulo.

## 4.2 — Lector de PDF y orden por posición

**Fecha:** 9 de diciembre de 2026

- Nuevo módulo `:platform:pdf` con la interfaz `LectorPdf` y la implementación
  `LectorPdfPdfBox` (PdfBox-Android 2.0.27.0). Devuelve `DocumentoPdf` con
  páginas y bloques de texto, cada uno con su caja y coordenadas.
- Límites de seguridad: 16 MB de archivo, 40 páginas y 20 s de extracción.
  Los fallos se devuelven como `Resultado.Fallo` con códigos estables
  (`pdf_demasiado_grande`, `pdf_demasiadas_paginas`, `pdf_tiempo_excedido` y
  `pdf_ilegible`); nunca se propaga una excepción del parser.
- La extracción usa `sortByPosition`, así que las líneas salen en orden de
  lectura aunque el PDF las escriba desordenadas. El PDF se procesa en memoria
  y no se guarda en disco.
- `:app` expone el lector en el grafo de dependencias y dependencias, bloqueos y
  metadatos de verificación quedan actualizados. R8 lo procesa desde ya.
- **Verificado:** `:platform:pdf:testDebugUnitTest` en verde con **5 pruebas**
  de los límites; `./gradlew check`, `:app:assembleDebug` y
  `:platform:pdf:compileDebugAndroidTestKotlin` en verde; `ktlintCheck` y
  `detekt` del módulo en verde. `:app:verificarPresupuesto` pasa con
  **14,32 MB** para el APK `foss` release: PdfBox añade 5,56 MB frente a los
  8,76 MB anteriores y sigue por debajo del límite de 25 MB.
- **Límite:** la prueba instrumentada que lee un PDF real solo se compila. En
  JVM no se puede ejecutar porque PdfBox-Android carga las métricas AFM desde
  los assets de Android, no desde el classpath; hace falta emulador o
  dispositivo.

## 4.1 — Modelo académico y esquema SQL

**Fecha:** 9 de diciembre de 2026

- `:core:model` estrena el paquete `academico`: `PeriodoAcademico` (años y
  meses de inicio y fin, mitad I/II y clave estable `II-2025`),
  `ProgramaAcademico`, `AsignaturaCursada` (con estado, cancelación y puesto de
  estímulo) y `MatriculaSemestre` (con sus sumas de control).
- `:core:database` sube al **esquema 2** con las tablas `periodo`, `programa`,
  `matricula` y `asignatura_cursada`, sus claves foráneas e índice por periodo.
  Las asignaturas se identifican por periodo + programa + código + grupo, así
  que dos grupos del mismo código no se pisan (anexo 15.2).
- La migración `1.sqm` solo crea tablas e índice; no toca `perfil`. El esquema
  de referencia `2.db` queda generado junto a `1.db`.
- La nueva base acepta una matrícula completa: créditos, promedios, nota,
  cancelación con fecha ISO y estímulo con puesto.
- **Verificado:** `:core:database:testDebugUnitTest` en verde con **10
  pruebas** (2 nuevas de migración y 8 de perfil); `verifyDebug…Migration` de
  SQLDelight en verde; `ktlintCheck` y `detekt` de `:core:database` y
  `:core:model` en verde.
- **Límite:** la migración real sobre SQLCipher + Android solo se podrá
  ejecutar en emulador o dispositivo; en JVM se probó con el driver SQLite de
  escritorio sobre el esquema 1 real.

## 3.4 — Retirada: sin bloqueo biométrico ni FLAG_SECURE

**Fecha:** 8 de diciembre de 2026

- Se **elimina la fase 3.4** del plan: no se implementará bloqueo biométrico,
  no se creará el módulo `:platform:*` previsto y no se añadirá
  `androidx.biometric`.
- Tampoco se activa `FLAG_SECURE`: Perfil y Carrera se pueden capturar y
  aparecen en la vista de recientes como el resto de la app.
- La decisión queda en `docs/ADR/0003-sin-bloqueo-biometrico.md`, y la sección
  7.2 y el recuento del plan se actualizan de 90 a **89 microfases**.
- La protección en reposo no cambia: SQLCipher con clave en Keystore,
  `allowBackup=false` y DataStore cifrado con Tink.
- **Riesgo aceptado:** con el teléfono desbloqueado se pueden ver y capturar
  Perfil y Carrera. No hay código ni pruebas que ejecutar para esta fase.

## 3.3 — Edición y tarjeta estudiantil

**Fecha:** 9 de diciembre de 2026

- `:feature:perfil` incorpora la edición completa: nombre obligatorio y campos
  opcionales (apellido, carrera, código, correo, teléfono, YouTube, GitHub y
  página web), con validación acumulada por campo desde `:core:domain`.
- Interruptores por dato para la tarjeta estudiantil; teléfono y correo siguen
  apagados por defecto. La vista previa de la tarjeta se actualiza al momento.
- El semestre se muestra como texto calculado y no se edita a mano, como fija
  el plan.
- Guardar recorta espacios, evita dobles envíos, persiste el perfil completo
  (incluidas las preferencias) en la base cifrada y actualiza la copia en
  memoria de la navegación. Cancelar descarta el borrador.
- `:app` pasa el repositorio a la pantalla de perfil y conserva el perfil
  actualizado tras guardar. El módulo no gana dependencias nuevas ni cambia el
  esquema: las columnas de preferencias ya existían desde 2.2.
- **Verificado:** `:feature:perfil:testDebugUnitTest` en verde con **14
  pruebas** (7 nuevas de edición y 7 del onboarding);
  `:app:testPlayDebugUnitTest` en verde con 7; `./gradlew check`,
  `:app:assembleDebug`, `:feature:perfil:compileDebugAndroidTestKotlin` y las
  compilaciones de `androidTest` de `:app` en verde. `:app:verificarPresupuesto`
  pasa con **8,76 MB** para el APK `foss` release.
- **Límite:** las 6 pruebas Compose de la pantalla de perfil solo se compilan.
  El recorrido real contra SQLCipher + Keystore sigue pendiente de emulador o
  dispositivo.

## 3.2 — Onboarding y primera ejecución

**Fecha:** 8 de diciembre de 2026

- `:feature:perfil` incorpora el onboarding: `EstadoOnboarding`,
  `ViewModelOnboarding` y `PantallaOnboarding`. Solo el nombre es obligatorio;
  el texto de apoyo recuerda que el resto es opcional y se puede añadir luego.
- El ViewModel valida con `:core:domain`, recorta espacios, evita dobles
  guardados y emite un evento de un solo disparo al terminar. No usa red.
- `:app` decide el arranque con `CargadorDePerfil`: sin perfil muestra el
  onboarding; con perfil abre la navegación habitual. La consulta es local y el
  manifiesto todavía no declara `android.permission.INTERNET`, así que la
  primera ejecución no puede depender de la red.
- Se añade el grafo de kotlin-inject (`ComponenteApp`) y `AplicacionCampusDigital`
  según el ADR 0001. La base y la clave del Keystore se crean de forma diferida
  dentro de una corrutina de E/S, no en el hilo principal.
- `PantallaPerfil` muestra ya el resumen guardado (nombre, apellido, carrera y
  código); la edición completa y la tarjeta llegan en la fase 3.3.
- **Verificado:** `:feature:perfil:testDebugUnitTest` en verde con **7 pruebas**
  del ViewModel; `:app:testPlayDebugUnitTest` en verde con **4 pruebas nuevas**
  del cargador y del repositorio diferido; `:feature:perfil:ktlintCheck`,
  `:app:ktlintCheck`, detekt, Konsist y `:app:assembleDebug` en verde.
  `:feature:perfil:compileDebugAndroidTestKotlin` compila las pruebas de
  interfaz del onboarding. `:app:verificarPresupuesto` también pasa: el APK
  `foss` release mide **8,75 MB** frente al límite de 25 MB.
- **Límite:** las pruebas de interfaz y el recorrido real con SQLCipher +
  Keystore se compilan, pero no se ejecutaron: este equipo no tiene emulador ni
  dispositivo. El flujo de decisión y la persistencia del ViewModel sí se
  probaron en JVM con un repositorio en memoria.

## 3.1 — Dominio de perfil y validadores

**Fecha:** 8 de diciembre de 2026

- Nuevo módulo puro `:core:domain` (Kotlin Multiplatform, sin dependencias de
  Android) para las reglas de negocio que no tocan la interfaz ni la base.
- `ValidadorDeTexto`, `ValidadorDeCorreo`, `ValidadorDeTelefono` y
  `ValidadorDeUrl`: reglas pequeñas y reutilizables. Un valor vacío se acepta en
  los campos opcionales; solo el nombre es obligatorio.
- `ValidadorDePerfil` combina las reglas y acumula todos los errores por campo,
  para que el formulario pueda señalarlos de una vez.
- Reglas aplicadas: nombre de hasta 80 caracteres; correo con una sola arroba y
  dominio con punto; teléfono de 7 a 15 dígitos (E.164) con separadores
  habituales; enlaces solo `https://`, con puerto válido y dominio esperado para
  GitHub y YouTube; semestre entre 1 y 20.
- **Verificado:** `./gradlew :core:domain:jvmTest`,
  `:core:domain:ktlintCheck`, `:core:domain:detekt` y `:arquitectura:test` en
  verde; **31 pruebas JVM** de propiedades con Kotest (6 de correo, 5 de
  teléfono, 8 de URL, 8 de perfil y 4 de texto). Las pruebas de capas confirman
  que `:core:domain` no importa Android.
- **Corrección de calidad:** el task `detekt` solo miraba `src/main` y dejaba
  fuera `src/commonMain` de los módulos KMP. Ahora analiza todos los `.kt` de
  `src`, así que estos validadores sí pasan por detekt.
- **Límite:** todavía no hay pantallas ni persistencia de estos errores; llegan
  con las fases 3.2 y 3.3.

## 2.4 — DataStore cifrado y verificación Ed25519

**Fecha:** 8 de diciembre de 2026

- `:core:security` incorpora las preferencias de privacidad
  (`PreferenciasDeSeguridad`: bloqueo biométrico y bloqueo de capturas).
- `AlmacenDePreferenciasDataStore` guarda cada valor cifrado con AEAD de Tink.
  Los nombres de las claves no son secretos; los valores sí. La clave de cada
  valor se usa también como dato autenticado adicional, de modo que no se puede
  intercambiar un texto cifrado entre dos preferencias sin que falle.
- `PreferenciasDeSeguridadFabrica` genera la clave AEAD con Tink y la envuelve
  con una clave maestra del Android Keystore; el archivo de DataStore solo
  contiene textos cifrados. Si el archivo se corrompe, se vuelve a los valores
  por defecto en vez de impedir abrir la app.
- `VerificadorDeFirma` y `VerificadorEd25519`: verificador reutilizable que
  usarán el feed y los horarios. Una firma incorrecta se traduce a `false`, sin
  propagar excepciones de formato.
- **Verificado:** `./gradlew :core:security:testDebugUnitTest` en verde;
  **13 pruebas JVM** (5 del verificador Ed25519, 4 del cifrador AEAD y 4 del
  almacén DataStore).
- **Límite:** la variante de producción que usa Android Keystore compila, pero
  no se ejecutó en un dispositivo. La prueba de aceptación del plan (vector
  Ed25519 válido e inválido) sí se ejecuta en JVM.

## 2.3 — SQLCipher y Keystore

**Fecha:** 8 de diciembre de 2026

- Nuevo módulo `:core:security` con `ProveedorDeClave` y
  `ProveedorDeClaveKeystore`: la clave de la base es aleatoria (32 bytes) y se
  guarda envuelta con AES-256-GCM en las preferencias privadas. La clave que la
  envuelve vive en el Android Keystore y no se puede exportar.
- `FactoriaDeDriver` abre la base con SQLCipher mediante
  `SupportOpenHelperFactory`; el nombre del archivo es configurable para las
  pruebas. La biblioteca nativa se carga explícitamente.
- `:app` mantiene `android:allowBackup="false"` para que la base cifrada no
  salga del dispositivo en una copia de seguridad.
- Pruebas instrumentadas nuevas: `BaseCifradaTest` (la misma clave reabre la
  base y otra clave no puede leerla) y `ProveedorDeClaveKeystoreTest` (la clave
  sobrevive entre instancias y `olvidarClave()` genera otra).
- **Verificado:** `:core:database:testDebugUnitTest` en verde y
  `:core:database:compileDebugAndroidTestKotlin` /
  `:core:security:compileDebugAndroidTestKotlin` compilan.
- **Límite:** las pruebas instrumentadas se compilan, pero no se ejecutaron:
  este equipo no tiene emulador ni dispositivo. El esquema sigue en versión 1 y
  no cambia entre 2.2 y 2.3, así que no hay migración de esquema que probar; la
  migración 1→2 se hará en la fase 4.1.

## 2.2 — SQLDelight inicial (perfil)

**Fecha:** 8 de diciembre de 2026

- Nuevo módulo `:core:database` con SQLDelight y el esquema `Perfil.sq`.
- La tabla `perfil` es de una sola fila (`id = 1` con `CHECK`), así que
  `INSERT OR REPLACE` reemplaza el perfil en vez de acumular filas.
- Consultas nombradas (`insertar`, `obtener`, `contar`, `borrar`) para que los
  nombres generados sean estables.
- `RepositorioDePerfilSql` implementa el contrato `RepositorioDePerfil` de
  `:core:model`: guarda, lee, borra y valida el nombre obligatorio sin propagar
  excepciones.
- `schemaOutputDirectory` configurado en `src/main/sqldelight/databases` para
  las migraciones futuras.
- **Verificado:** `./gradlew :core:database:testDebugUnitTest` en verde;
  **8 pruebas JVM** de CRUD, fila única, guardado inválido y borrado.
- `gradle.lockfile` del módulo generado.

## 2.1 — Errores, registro seguro y dominio base

**Fecha:** 8 de diciembre de 2026

- Nuevo módulo `:core:common` (Kotlin puro, sin Android):
  - `Resultado<T>` (`Exito`/`Fallo`) con `map`, `enExito`, `enFallo` y
    `valorO`, para controlar errores sin excepciones.
  - `RegistroSeguro`: recibe campos estructurados y rechaza el valor de toda
    clave que parezca personal (correo, teléfono, cédula, nombre, código,
    nota, clave, token…) o de todo valor que parezca un correo, un teléfono o
    una identificación. Un campo rechazado no aborta el registro.
- `:core:model` incorpora `RepositorioDeEstadoImportacion`, la interfaz del
  dominio que usará el botón flotante y que sustituirá el estado en memoria
  cuando exista la base cifrada.
- `:app` pasa a usar esa interfaz y añade `DestinoDeRegistroLogcat`, que solo
  escribe lo que `RegistroSeguro` ya saneó.
- Reglas Konsist ampliadas: los módulos puros no importan Android y las
  pantallas no tocan SQL directamente.
- **Verificado:** `./gradlew check` en verde; **11 pruebas JVM** (7 del
  logger, 4 de `Resultado`) más las 3 de visibilidad del botón flotante.
- **Límite:** la prueba de aceptación («logger rechaza campos sensibles») se
  ejecuta en JVM; en la fase 16.5 se añadirá el escaneo OSV y el SBOM.

## 1.4 — FAB global y accesibilidad

**Fecha:** 8 de diciembre de 2026

- `FabImportarDatos` vive en la estructura global (`Scaffold` de
  `NavegacionPrincipal`), no en cada pantalla: se muestra en todas mientras no
  exista importación válida y desaparece al importar.
- `EstadoImportacion` en `:app` es la fuente de verdad; `registrarImportacion()`
  lo oculta y `borrarImportacion()` lo hace reaparecer (plan 8.1).
- Variante compacta (círculo con icono) para pantallas con acciones propias, y
  `EstadoFab` + `Modifier.contraerAlDesplazarse` para contraerlo al desplazar.
- Accesibilidad: descripción accesible en la variante compacta, zona táctil de
  56 dp (mínimo 48), texto en sp que sigue la escala del sistema y contraste AA
  de la paleta del tema.
- Mientras el importador no exista (fase 4), pulsar el botón muestra un aviso
  efímero; no hay un botón que no haga nada.
- **Verificado:** `./gradlew check` en verde; 3 pruebas JVM
  (`EstadoImportacionTest`) pasan.
- **Límite:** las 4 pruebas de interfaz (`FabImportarDatosTest`) compilan y se
  generan en el APK de pruebas, pero no se ejecutaron: este equipo no tiene
  emulador ni dispositivo conectado.

## 1.3 — Navegación de cinco destinos

**Fecha:** 8 de diciembre de 2026

- Barra inferior con Perfil, Carrera, Campus, Asuntos e Historia.
- `NavHost` con `saveState`/`restoreState`: al cambiar de pestaña se conserva el
  estado de cada sección y no se apilan pantallas.
- Módulos `:feature:perfil`, `:feature:carrera`, `:feature:campus`,
  `:feature:asuntos` y `:feature:historia`, cada uno con su pantalla vacía y un
  texto que explica qué llegará en fases posteriores.
- `MainActivity` queda reducida a tema + navegación.
- **Verificado:** `./gradlew check` y `:app:assembleDebug` en verde.
- **Límite:** la aceptación «navegación fluida y estado conservado» está
  implementada en código, pero la comprobación visual en dispositivo queda
  pendiente de la primera ejecución en emulador o teléfono.

## 1.2 — Componentes base

**Fecha:** 8 de diciembre de 2026

- `:core:designsystem` incorpora botón, tarjeta, cápsula de horario, encabezado
  de sección y estado vacío.
- El botón admite variantes, icono, estado de carga y descripción accesible.
- La tarjeta usa un único objetivo táctil cuando es pulsable.
- **Pruebas de UI** para los cinco componentes en `androidTest`.
- **Verificado:** `./gradlew check` en verde y `assembleDebugAndroidTest`
  compilado.
- **Límite:** las pruebas de UI no se ejecutaron por falta de emulador.

## 1.1 — Tema y tipografía

**Fecha:** 8 de diciembre de 2026

- Nuevo módulo `:core:designsystem`.
- Paleta clara y oscura con contraste AA, tipografía Material 3 y formas
  comunes.
- `TemaCampusDigital` sigue el modo oscuro del sistema y permite color dinámico
  opcional en Android 12+ (apagado por defecto).
- Vistas previas de tema claro y oscuro.
- **Verificado:** `./gradlew check` en verde.

## 0.5 — R8, sabores y tamaño

**Fecha:** 8 de diciembre de 2026

- Sabores `play` (por defecto) y `foss`.
- `release` con R8 y reducción de recursos; reglas base comentadas en
  `app/proguard-rules.pro`.
- Tarea `:app:verificarPresupuesto` con límite de 25 MB para el APK universal
  `foss`.
- **Verificado:** APK `foss` release de **0,74 MB**; tarea de presupuesto en
  verde.
- **Límite:** el APK de release todavía no está firmado.

## 0.4 — Compilación reproducible

**Fecha:** 8 de diciembre de 2026

- Bloqueo de dependencias (`dependencyLocking`) y `gradle.lockfile` por módulo.
- `gradle/verification-metadata.xml` con sumas SHA-256 de todas las
  dependencias resueltas.
- `Containerfile` con JDK 21, Android SDK y diffoscope.
- `tools/reproducibilidad/verificar.sh`: compila dos veces sin caché y compara
  los APK byte a byte.
- **Verificado:** dos compilaciones completas produjeron el mismo SHA-256
  (`7c342f5d…` en la última ejecución).
- **Límite:** la comprobación aún no corre en la integración continua; se hará
  en la fase 16.6. Google Play vuelve a firmar, así que la garantía byte a byte
  aplica al APK `foss` (ver ADR 0002).

## 0.3 — Calidad y arquitectura

**Fecha:** 8 de diciembre de 2026

- detekt y ktlint aplicados a todos los módulos; configuración común en
  `config/detekt/detekt.yml` y `.editorconfig`.
- Módulo `:arquitectura` con pruebas Konsist:
  - `core:model` no puede importar Android.
  - los archivos del modelo deben declarar el paquete esperado.
- Flujo de integración continua en `.github/workflows/ci.yml`.
- **Verificado:** `./gradlew check` en verde. Se introdujo a propósito un import
  de `android.os.Bundle` en el modelo y la prueba **falló**; al retirarlo volvió
  a pasar.

## 0.2 — Convenciones de build

**Fecha:** 8 de diciembre de 2026

- `build-logic` con plugins de convención:
  `campodigital.kotlin.jvm`, `campodigital.kmp.biblioteca`,
  `campodigital.android.biblioteca`, `campodigital.android.aplicacion` y
  `campodigital.android.compose`.
- JDK toolchain 21, `compileSdk 37`, `targetSdk 36`, `minSdk 26`.
- Módulos `:app` y `:core:model` (KMP).
- **Verificado:** `./gradlew :app:assembleDebug` en verde.

## 0.1 — Repo base y licencia

**Fecha:** 8 de diciembre de 2026

- Repositorio git, wrapper de Gradle 9.5.0 con SHA-256, catálogo de versiones,
  GPL-3.0-or-later, README, `.gitignore` y ADR 0001.
- Copia del plan en `docs/PLAN.html`.
- **Verificado:** `./gradlew help`.

## Estado global

| Hito | Microfases | Avance por tokens |
|------|-----------:|------------------:|
| M0 · Fundaciones | 5/5 | 100 % |
| M1 · Diseño y navegación | 4/4 | 100 % |
| M2 · Seguridad y persistencia | 4/4 | 100 % |
| M3 · Perfil | 3/3 | 100 % |
| M4 · Importador del SIRA | 9/9 | 100 % |
| M5 · Carrera | 4/4 | 100 % |
| M6 · Horario y Tareas | 14/14 | 482 320 / 482 320 (100 %) |
| M7 · Publicación temprana | 0/1 | pospuesta para después de M16 |
| M8 · Compartir | 2/5 | 61 840 / 61 840 (100 % de las fases 8.1–8.2) |
| M9–M16 | 0/47 | 0 % |
| **Total** | **45/96** | **1 495 920 / 3 254 880 (46,0 %)** |

Falta aproximadamente el **54,0 % del esfuerzo estimado**. M6 queda cerrado y la
app es publicable como primera versión. La fase 7.1 está preparada, pero se hará
al final, después de M16; sigue la 8.3.

## Pendiente inmediato

- 8.3: protocolo BLE (X25519, código de 6 dígitos, AEAD y fragmentación).
- Comprobar en Android los recordatorios con la app cerrada y tras reiniciar.
- Ejecutar por primera vez las pruebas instrumentadas en un emulador o
  dispositivo real (incluidas las de compartir la tarjeta).
- Al final: cerrar 7.1 con cuenta, política publicada, AAB firmado y 12 testers
  durante 14 días.
- Decidir los puntos abiertos del plan (orden del nombre importado, espejos del
  feed, fuente de verdad de estados del campus, D11, Bluetooth, noticias,
  licencia de fotos, reglas académicas y cuenta de Play).

## Continuación Campus — intervención pendiente de compilación
- Plano de puntos con catálogo recuperado del APK; seguimiento de GPS en primer plano y restablecimiento de vista completa.
- Exportador de capas OSM y compilación opcional por ABI. Datos cartográficos reales, accesos revisados y validación Android pendientes.

## Acumulado 02 — motor vectorial y cierre de bloqueos (pendiente de Android)
- Motor Canvas acotado a Meléndez, sin MapLibre; mapa base y mapa editorial compartidos, GPS y ruta A* preservados.
- Generación vectorial desde OSM XML/JSON, hash de extracto compartido, candidatos de accesos documentales, discontinuidades explícitas sin enlaces ficticios.
- Auditoría release semántica y preparación de 48 candidaturas de Memoria sin publicar contenido no autorizado.
- Pendientes extracto real, revisión de accesos y contenido, regeneración de locks, compilación y pruebas de campo.
