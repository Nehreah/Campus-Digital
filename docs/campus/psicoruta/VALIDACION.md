# Validación de integración · Mapa PsicoRuta 04

Fecha de registro: 2026-12-25.

## 1. Entorno de ejecución (M0)

- **Java:** OpenJDK 21.0.13.1 (`21.0.13.1+2-1-24.04.1-Ubuntu`).
- **Gradle:** 9.5.0 (mediante `./gradlew`), `compileSdk = 37`, Kotlin `2.4.21`, AGP `9.3.1`.
- **Compilador Kotlin independiente (`kotlinc`):** No instalado en `PATH`; se ejecutó `tools/campus-map/PruebasMelendez.kt` usando `K2JVMCompiler` de `kotlin-compiler-embeddable-2.3.20.jar` incluido en la caché de Gradle.
- **Dispositivo / Emulador Android (`adb devices -l`):** Sin dispositivos conectados en el entorno.

## 2. Comandos y resultados reales

| Comprobación | Comando | Resultado |
|---|---|---|
| Geometría, teselas y 280 rutas | `python3 -B tools/campus-map/verificar_psicoruta.py` | **OK** · 499 teselas y 280 rutas verificadas (113 desvíos al excluir los dos nodos de E20). |
| Suites Python de auditoría y rendimiento | `for suite in performance campus-map integration-audit quality-audit release-audit; do python3 -B -m unittest discover -s "tools/$suite"; done` | **OK** · 102 pruebas (`12 + 22 + 21 + 13 + 34`) aprobadas. |
| Batería JVM del mapa (`PruebasMelendez.kt`) | Compilación y ejecución con `K2JVMCompiler` + `kotlin-stdlib` de Gradle (incluye pausas exteriores 15/45/120 s, llegada ≤ 12 m / 4 s y manifiesto) | **OK** · `OK · A* frente a 280 referencias, búsqueda, horario, posición y paquete`. |
| Compilación mapa + APK debug + unitarias + lint | `./gradlew :feature:campus:compileDebugKotlin :app:assembleFossDebug :app:testFossDebugUnitTest :feature:campus:lintDebug --console=plain` | **BUILD SUCCESSFUL** (`app-foss-debug.apk`: 34 MiB). |
| Pruebas unitarias JVM y dominio | `./gradlew :app:testFossDebugUnitTest :core:domain:allTests --console=plain` | **BUILD SUCCESSFUL** (todas las pruebas unitarias de `:app` y `:core:domain` aprobadas). |
| APK FOSS release final y dominio | `./gradlew :app:assembleFossRelease :core:domain:allTests --console=plain` | **BUILD SUCCESSFUL** (`app-foss-release-unsigned.apk`: 16 MiB ≤ 25 MiB, SHA-256 `f0d305c02cfc6f29c5e6373cebeb18b7c81cdbf585471de6519914c5dd577e0b`). |
| Pruebas instrumentadas Android | `./gradlew :app:connectedFossDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.campusdigital.campus.MapaMelendezTest` | **No ejecutado** (no hay dispositivo o emulador Android conectado). |

## 3. Rutas modificadas / integradas

- **Integración del parche (`Mapa_CampusDigital.patch`, 20 archivos verificados con `CAMBIOS.sha256`):**
  - `app/src/main/kotlin/com/campusdigital/navegacion/NavegacionPrincipal.kt`
  - `app/src/main/kotlin/com/campusdigital/navegacion/AgendaMapa.kt`
  - `app/src/androidTest/kotlin/com/campusdigital/campus/MapaMelendezTest.kt`
  - `feature/perfil/src/main/kotlin/com/campusdigital/feature/perfil/PantallaPerfil.kt`
  - `feature/campus/src/main/kotlin/com/campusdigital/feature/campus/PantallaCampus.kt`
  - `feature/campus/src/main/kotlin/com/campusdigital/feature/campus/melendez/` (`Agenda.kt`, `AlmacenPlano.kt`, `Campus.kt`, `ControlDetalle.kt`, `FondoDetalle.kt`, `PanelMapa.kt`, `Paquete.kt`, `Plano.kt`, `Seguimiento.kt`)
  - `feature/campus/src/main/assets/psicoruta/melendez.tsv`
  - `docs/campus/psicoruta/melendez-v1.mbtiles` y `docs/campus/psicoruta/rutas_referencia.csv`
  - `tools/campus-map/` (`PruebasMelendez.kt`, `probar_melendez.sh`, `verificar_psicoruta.py`)
- **Plan y documentación:**
  - `docs/PLAN.html` actualizado con `Plan_CampusDigital_v4(1).html`.
  - `docs/campus/psicoruta/PLAN_MAPA.md` copiado al proyecto.
  - Eliminada la carpeta temporal `docs/implementación`.
- **Correcciones de compilación / Lint preexistentes para habilitar pruebas y release:**
  - `app/src/main/res/xml/excluir_extraccion.xml` y `app/src/main/res/xml/excluir_respaldo.xml`: ajuste de `path="./"` a `path="."` en `database` y `sharedpref` para cumplir `[FullBackupContent]` en `lintVitalFossRelease`.
  - `core/domain/src/commonTest/kotlin/com/campusdigital/core/domain/memoria/CatalogoMemoriaTest.kt`: extracción de `evento.fecha.inicio` a variable local para evitar error de smart-cast entre módulos en Kotlin 2.4.21.
  - `app/src/test/kotlin/com/campusdigital/asuntos/` (`CatalogoAsambleaTest.kt`, `CatalogoRepresentacionTest.kt`, `EstadoModeracionTest.kt`, `GeneradorRelatoriaTest.kt`, `PoliticaAlarmaModeracionTest.kt`, `SeccionAsuntosTest.kt`): migración de imports JUnit 4 (`org.junit.Assert` / `org.junit.Test`) a `kotlin.test` para alinear con JUnit 5 del módulo `:app`.

- **Avances M2–M4 integrados en esta sesión:**
  - `PanelMapa.kt`, `PantallaCampus.kt`, `AgendaMapa.kt`, `NavegacionPrincipal.kt`: transferencia de vista previa de ruta al ampliar desde el minimapa, recarga de agenda al cambiar perfil/importación distinguiendo ausencia de horario frente a error de lectura, aislamiento por perfil de portería/pausa/GPS, pausas exteriores de 15/45/120 s sin listener entre mediciones, detección de llegada (≤ 12 m y ≤ 12 m de precisión sostenida ≥ 4 s) deteniendo el GPS, opt-in independiente para seguimiento previo a clase (30 min) y búsqueda con `ImeAction.Search`.
  - `Paquete.kt`: respaldo temporal previo al reemplazo, rollback automático de `melendez-v1.mbtiles` si falla la sustitución y parser/validación de manifiesto (`ManifiestoPaquete`, `parsearManifiesto`, `validarManifiesto`) respetando el modo `Solo local`.
  - `Plano.kt`: caché de geometrías (`GeometriaPlano`, `rutaPath` y `Paint`) con `withTransform` para evitar reconstruir rutas `Path()` por fotograma durante zoom y desplazamiento, y descripción semántica para TalkBack de destino y distancia de ruta.

## 4. Pendientes (M3–M4 y campo)

- **Instrumentación en dispositivo/emulador:** ejecutar `MapaMelendezTest` y la suite `connectedFossDebugAndroidTest`.
- **M3 (actualización):** canal de actualización cartográfica opcional con manifiesto verificado y rollback.
- **M4 (cierre y campo):** medir tiempos de cuadro en zoom/arrastre, reutilizar rutas de dibujo si hay regresión, validar TalkBack, tema oscuro, fuentes grandes y transitabilidad física de porterías, desvíos de E20, A2, C7, E23 y B18.
