# 16.4 — Rendimiento y perfiles base (intervención parcial)

## Estado y objetivo

El objetivo de aceptación del plan es una mejora de arranque medida. No se dispone de APK release, módulo Gradle raíz, dispositivo ni `adb` en el entorno de esta entrega. No se ha generado ningún perfil ART ni se ha modificado la configuración Gradle de producción. No hay cifras de rendimiento real.

## Medición preliminar reproducible

`tools/performance/medir.py` recoge `am start -W` (TotalTime, aproximación de presentación inicial; no tiempo hasta contenido útil) y `dumpsys meminfo` (TOTAL PSS en KiB del proceso, no el consumo completo de un conjunto multiproceso). Usa un dispositivo de pruebas por USB, un APK único ya instalado y verificado por SHA-256, diez arranques por defecto, cinco segundos de estabilización y no borra datos. Si Android indica un arranque no frío o un error, invalida la captura. No vacía la caché del sistema: es arranque frío de proceso, no arranque frío de disco. El operador debe verificar que el APK es FOSS release y que se trata del mismo dispositivo físico, sin redes alternativas (Ethernet, tethering USB), con condiciones térmicas, carga, datos locales y compilación ART comparables. Los indicadores de modo avión y Wi-Fi son comprobaciones parciales, no prueba de ausencia de red. No usar datos reales ni ejecutar sobre el teléfono de uso diario. No se recogen pantallas, datos académicos ni identificadores seriales en el informe.

```sh
python3 -B -m unittest discover -s tools/performance -v
# Sustituir los valores de ejemplo por el serial y applicationId de la variante real.
python3 tools/performance/medir.py capture --serial SERIAL \
  --package com.campusdigital --activity .MainActivity \
  --apk ruta/foss-release.apk --scenario offline --fixture sintetico-v1 \
  --test-device --output sin-perfil-offline.json
# Repetir con el mismo conjunto de datos y condiciones para el APK con perfil.
python3 tools/performance/medir.py compare sin-perfil-offline.json con-perfil-offline.json
```

El comparador calcula mediana, percentil 90 por rango más próximo y cambio porcentual (negativo = reducción). Rechaza condiciones registradas diferentes, muestras insuficientes y métricas ausentes. No emite una acreditación automática. Los hashes identifican el APK pero no certifican su variante ni el estado ART. Para evaluar la causalidad del perfil, usar Macrobenchmark sobre la misma compilación optimizada y controlar CompilationMode.

## Perfil base versionado (pendiente en proyecto completo)

1. Recuperar wrapper, settings, catálogo, locks y configuración real de `:app`. Usar plantilla Baseline Profile Generator de Android Studio compatible con el AGP instalado; no introducir versiones supuestas ni reemplazar los locks.
2. Crear módulo de generación/benchmark separado, apuntado a la variante FOSS release minificada y profileable para mediciones. No incluir el módulo de prueba en el APK distribuido. Configurar `saveInSrc = true`, `automaticGenerationDuringBuild = false`; confirmar los nombres de tareas y rutas generadas en la versión real del plugin. Generación manual, no durante cada build. Versionar los archivos generados `baseline-prof.txt` y, si procede, `startup-prof.txt`, con procedencia (commit, escenario y variante); no escribir reglas de perfil inventadas.
3. Usar datos sintéticos locales precargados. Capturar el inicio, apertura de horario, noticias, carrera, listado Campus, búsqueda local, mapa cuando haya teselas y Memoria (cronología, biblioteca, retos con catálogo sintético aprobado para pruebas). No generar tráfico, iniciar sesión ni pedir permisos para el perfil. Incluir una trayectoria con modo avión y última versión válida ya almacenada.
4. Medir con `StartupTimingMetric` en arranque frío de proceso, comparar `CompilationMode.None()` y `CompilationMode.Partial(baselineProfileMode = BaselineProfileMode.Require)` sobre el mismo binario; medir navegación con `FrameTimingMetric` por separado. Registrar al menos diez iteraciones por condición y repetir si hay calentamiento o variabilidad alta. Medir tiempo hasta contenido útil con `reportFullyDrawn()` solo después de que los datos locales iniciales estén listos; no esperar sincronización de red. No confundir TTID y TTFD.
5. Confirmar la inclusión del perfil en el APK release, ejecución R8, el presupuesto de 25 MiB y prueba de arranque real. Conservar los resultados en un informe local de pruebas, sin telemetría de usuarios. Acreditar solo con reducción repetible de arranque, sin regresiones de persistencia local, memoria o navegación; el plan no establece umbrales numéricos adicionales.

## Matriz local-first de aceptación (pendiente Android)

| Caso | Evidencia exigida |
|---|---|
| Primera instalación en modo avión | Arranque y acceso al contenido inicial incluido; indicar datos no descargados sin bloquear. |
| Segunda apertura sin conexión | Horario y noticias previos legibles sin esperar red; medir TTID y TTFD. |
| Reinicio del teléfono / cierre de proceso | Última versión válida y datos privados intactos. |
| Actualización fallida durante descarga | Datos anteriores permanecen visibles; interfaz sigue respondiendo. |
| Actualización correcta | Activación atómica; nueva versión visible sin reinstalar. |
| Limpieza de caché temporal | No elimina persistencia local. |
| Navegación repetida Campus y Memoria | Medir PSS y frames; revisar crecimiento sostenido y recursos liberados. |
| APK optimizado con perfil | Recursos offline presentes, prueba de humo R8 y presupuesto de 25 MiB. |

El comparador no acredita ninguna de estas pruebas funcionales. La actualización del horario en ejecución continúa pendiente. No se cambia código de ejecución, preferencias ni permisos en esta entrega.

## Referencias de implementación

- Android Developers: https://developer.android.com/topic/performance/baselineprofiles/create-baselineprofile
- Android Developers: https://developer.android.com/topic/performance/baselineprofiles/measure-baselineprofile
- Android Developers: https://developer.android.com/codelabs/android-baseline-profiles-improve
- Android Developers: https://developer.android.com/tools/dumpsys
