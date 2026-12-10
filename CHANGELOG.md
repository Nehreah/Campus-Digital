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
- `AsignaturaCursada` incorpora `editadoManual`. Las filas corregidas en la
  vista previa nunca se sobrescriben con la reimportación; las filas que ya no
  aparecen en el PDF también se conservan.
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
- **Verificado:** dos importaciones seguidas dejan 27 filas y 0 nuevas en la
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
| M4 · Importador del SIRA | 8/9 | 88 % |
| M5–M16 | 0/71 | 0 % |
| **Total** | **24/96** | **24,1 %** |

Falta aproximadamente el **75,9 % del esfuerzo estimado**. La primera versión
publicable (cierre de M6) necesita aún las fases 5.x y 6.x: alrededor del
**18,8 % del esfuerzo total**.

## Pendiente inmediato

- 4.9: guardado transaccional y pruebas golden/fuzz de aceptación.
- Ejecutar por primera vez las pruebas instrumentadas en un emulador o
  dispositivo real.
- Decidir los puntos abiertos del plan (orden del nombre importado, espejos del
  feed, fuente de verdad de estados del campus, D11, Bluetooth, noticias,
  licencia de fotos, reglas académicas y cuenta de Play).
