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
