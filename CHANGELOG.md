# Manual de cambios — CampusDigital

Registro cronológico de lo implementado, cómo se verificó y qué queda pendiente.
El plan completo está en [`docs/PLAN.html`](docs/PLAN.html) y las decisiones
arquitectónicas en [`docs/ADR/`](docs/ADR/).

## Convenciones

- Cada entrada corresponde a una microfase del plan (sección 9).
- «Verificado» significa que el comando indicado se ejecutó en este equipo y
  terminó sin errores. No se marca como verificado nada que solo se haya escrito.
- Las pruebas instrumentadas (`androidTest`) se compilan, pero todavía no se
  ejecutan: este equipo no tiene emulador ni dispositivo conectado.
- El porcentaje de avance se calcula con los tokens estimados por el propio plan
  (columna «Tokens est.»), no con el número de archivos.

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
| M2 · Seguridad y persistencia | 1/4 | 24 % |
| M3–M16 | 0/77 | 0 % |
| **Total** | **10/90** | **10,3 %** |

Falta aproximadamente el **89,7 % del esfuerzo estimado**. La primera versión
publicable (cierre de M6) concentra el 40 % del plan; para llegar a ella falta
alrededor del **31 % del esfuerzo total**.

## Pendiente inmediato

- 2.2: SQLDelight inicial del perfil (esquema versión 1, driver Android y
  repositorio de perfil).
- Ejecutar por primera vez las pruebas instrumentadas en un emulador o
  dispositivo real.
- Decidir los puntos abiertos del plan (espejos del feed, fuente de verdad de
  estados del campus, D11, Bluetooth, noticias, licencia de fotos, reglas
  académicas y cuenta de Play).
