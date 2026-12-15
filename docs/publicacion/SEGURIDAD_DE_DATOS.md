# Seguridad de datos — respuestas para Play Console

Estado comprobado sobre el APK `foss` de la versión 0.1.0 y el manifiesto
fusionado. **Toda la información se procesa y se guarda en el dispositivo.**

## Sección «Recopilación y seguridad de datos»

| Pregunta | Respuesta |
|---|---|
| ¿La app recopila o comparte alguno de los tipos de datos obligatorios? | **No** |
| ¿Todos los datos recopilados se cifran en tránsito? | No aplica: no se recopilan datos |
| ¿Ofreces una forma de solicitar la eliminación de datos? | No hay cuentas ni datos en servidores. Al desinstalar se borran la base cifrada y los anexos |

Al responder **No**, las secciones de tipos de datos y de uso quedan vacías.

## Justificación

Google Play define «recopilar» como transmitir datos fuera del dispositivo.
CampusDigital:

- no declara el permiso `INTERNET`;
- no tiene servidores, cuentas, analítica, publicidad ni informes de fallos;
- no incluye SDK de redes sociales, publicidad o atribución;
- lee el PDF del SIRA en memoria y no lo copia;
- guarda el perfil, el historial, el horario, las tareas, los compañeros y los
  anexos solo en el almacenamiento privado de la app;
- entrega un archivo a otro visor únicamente cuando el usuario pulsa «Abrir»,
  con un permiso temporal de solo lectura.

El acceso local a contactos y archivos no se declara como recopilación porque no
sale del dispositivo. El selector de contactos y el selector de archivos son
interfaces del sistema; la app no recibe permiso para leer esas fuentes por su
cuenta.

## Permisos declarados

| Permiso | Motivo | Datos personales |
|---|---|---|
| `android.permission.POST_NOTIFICATIONS` | Recordatorios locales de tareas | No |
| `android.permission.RECEIVE_BOOT_COMPLETED` | Reprogramar recordatorios al reiniciar | No |
| `com.campusdigital.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | Permiso interno que genera AndroidX para receptores no exportados | No |

Comprobación:

```bash
/home/nehreah/Android/Sdk/build-tools/36.0.0/aapt dump permissions \
  docs/CampusDigital-foss-debug.apk
```

Salida esperada: solo los permisos de la tabla anterior. **No debe aparecer**
`android.permission.INTERNET`, `READ_CONTACTS`, `READ_EXTERNAL_STORAGE`,
`ACCESS_FINE_LOCATION`, `CAMERA` ni `RECORD_AUDIO`.

## Prácticas de seguridad que se pueden declarar

- Datos cifrados en reposo con SQLCipher (AES-256) y clave en Android Keystore.
- Anexos cifrados en el almacenamiento privado.
- Copia de seguridad de Android desactivada (`allowBackup=false`).
- Sin publicidad ni rastreadores de terceros.

No se marca «revisión de seguridad independiente» porque no se ha contratado.

## Bibliotecas de terceros

| Biblioteca | Uso | ¿Transmite datos? |
|---|---|---|
| AndroidX / Jetpack Compose | Interfaz y ciclo de vida | No |
| SQLDelight + SQLCipher | Base de datos cifrada | No |
| PdfBox-Android | Lectura local del PDF del SIRA | No |
| kotlinx.coroutines / serialization | Concurrencia y paquetes locales | No |
| Kotlin Inject | Inyección de dependencias | No |

El sabor `play` incorporará actualizaciones integradas en la fase 10.2. Antes de
publicar esa versión hay que revisar si el SDK de Play añade declaraciones; no
debe recopilar datos personales para la función de actualización.

## Cuándo hay que actualizar esta declaración

Volver a revisar el formulario si se añade:

- permiso `INTERNET` o cualquier llamada de red;
- feed de noticias, actualizaciones descargadas o mapas en línea (M9, M10, M13);
- analítica, informes de fallos, publicidad o compras;
- cuentas, sincronización o respaldo en la nube;
- acceso directo a contactos, ubicación, cámara, micrófono o almacenamiento
  completo.

## Evidencia para la revisión interna

- `app/src/main/AndroidManifest.xml`: permisos y `allowBackup="false"`.
- `core/database/src/main/kotlin/com/campusdigital/core/database/FactoriaDeDriver.kt`:
  SQLCipher y Keystore.
- `platform/contacts/src/main/kotlin/com/campusdigital/platform/contacts/SelectorDeContacto.kt`:
  selector del sistema sin `READ_CONTACTS`.
- `docs/privacidad.html`: texto público de la política.
