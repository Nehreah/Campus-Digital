# Seguridad y privacidad de CampusDigital

Auditoría de fuente — microfase 16.2. No constituye certificación del APK ni auditoría externa. El objetivo es reducir permisos, minimizar la exposición de datos y conservar el funcionamiento offline.

## Inventario de permisos declarados por el proyecto

| Permiso Android | Necesidad y alcance |
|---|---|
| `INTERNET` | Descargas de contenido público firmado, imágenes verificadas y actualizaciones. No se emplea para sincronizar el perfil privado. |
| `ACCESS_NETWORK_STATE` | Consultar conectividad y respetar las preferencias de descarga. |
| `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` | Ubicación puntual del mapa, solicitada al usar esa función; BLE heredado también necesita ubicación hasta API 30. No se declara ubicación en segundo plano. |
| `BLUETOOTH`, `BLUETOOTH_ADMIN` | Descubrimiento e intercambio voluntario BLE hasta API 30. |
| `BLUETOOTH_SCAN`, `BLUETOOTH_ADVERTISE`, `BLUETOOTH_CONNECT` | Intercambio BLE desde API 31; escaneo marcado `neverForLocation`. |
| `POST_NOTIFICATIONS` | Avisos de tareas, feed y moderación; permiso de ejecución desde API 33. |
| `SCHEDULE_EXACT_ALARM` | Avisos precisos cuando el sistema lo permite; acceso especial, no permiso de ejecución convencional. Si no se concede, no se garantiza puntualidad. |
| `VIBRATE` | Avisos de moderación y notificaciones. |
| `RECEIVE_BOOT_COMPLETED` | Reconstrucción de recordatorios tras reinicio. |

Son 13 permisos distintos en los cuatro manifiestos fuente. No hay permisos declarados de cámara, micrófono, contactos, SMS, almacenamiento general ni ubicación en segundo plano. El selector SAF permite el acceso a documentos seleccionados expresamente. Los permisos de las dependencias, incluyendo Play, se deben revisar en el manifiesto fusionado; este inventario no afirma cubrirlos.

## Componentes y comunicaciones

- `MainActivity`: exportada solo para el lanzador; no procesa entradas externas arbitrarias en el código revisado.
- `ProveedorDeAnexos`: no exportado, lectura por URI concedida o UID propio; valida autoridad, esquema e identificador. No permite insertar, modificar o borrar mediante el proveedor. El visor externo puede conservar una copia una vez autorizada la lectura.
- `FileProvider`: no exportado; solo expone la subcarpeta `compartir/` de la caché mediante concesión explícita. No se expone la raíz de almacenamiento.
- Receptores de alarmas y recordatorios: no exportados. Los recordatorios filtran acciones admitidas. Revisar entrega y cancelación de PendingIntent inmutables en dispositivo.
- Red: `usesCleartextTraffic=false`, configuración TLS con CA del sistema, sin excepciones de depuración. `ClienteHttpFeed` exige HTTPS en producción, rechaza URL vacías, no sigue redirecciones y limita tamaños. La firma de catálogos y SHA-256 son controles independientes de TLS. No se añade pinning de certificados: requiere una estrategia de rotación y recuperación que no está definida.
- No se debe confiar en extensiones, nombres de archivos, enlaces, catálogos, PDFs ni documentos importados. Validar antes de persistir o abrir. No incluir datos personales en logs, crash reports ni fixtures.
- La variante Play usa servicios de actualización de Google; la FOSS no incorpora esa dependencia propietaria. La auditoría de tráfico de ambas variantes sigue pendiente.

## Respaldo y almacenamiento

SQLCipher protege la base privada en reposo; el Keystore protege las claves locales. La copia `.cdbak` de 16.1 es una exportación explícita cifrada por frase de paso, distinta de Auto Backup. `allowBackup=false` se complementa con exclusiones para almacenamiento privado, bases, preferencias, externo propio y almacenamiento protegido del dispositivo, tanto en reglas antiguas como para nube y transferencia D2D de Android 12+. Algunos fabricantes tratan las migraciones de forma distinta: comprobar en hardware. No se configura transferencia a iOS; no hay identificador ni equipo iOS aprobado. El respaldo no incluye actualmente todas las preferencias DataStore. Un dispositivo desbloqueado, rooteado o comprometido no queda protegido por estas medidas frente a todos los ataques.

## Pruebas reproducibles

Desde la raíz:

```sh
python3 tools/security-audit/auditar.py
python3 -m unittest discover -s tools/security-audit -v
./gradlew :app:processFossReleaseMainManifest :app:processPlayReleaseMainManifest :core:network:testDebugUnitTest --console=plain
```

La auditoría Python usa solo la biblioteca estándar, revisa manifiestos fuente y reglas XML. No analiza bytecode ni dependencias. Revisar los informes de fusión y manifiestos resultantes de ambas variantes; en release no deben aparecer componentes o permisos no justificados, respaldos habilitados ni depuración. Inspeccionar el APK final con `apkanalyzer manifest print` y `apkanalyzer manifest permissions` y contrastar el inventario. Validar en dispositivos de API 26–30, 31–32 y 33+: permiso BLE, ubicación aproximada/precisa, revocación de URI, notificaciones, alarmas, transferencia D2D y ausencia de tráfico HTTP. Confirmar la ausencia de rastreo de ubicación en segundo plano y de peticiones de datos privados con captura de tráfico en entorno propio. No realizar pruebas con datos reales de estudiantes.

Resultados de esta entrega: nueve pruebas Python y tres comprobaciones Kotlin/JVM aisladas de URL aprobadas. Pendientes compilación Gradle, JUnit oficial, prueba de acceso interaplicación, manifiestos fusionados, análisis de dependencias y APK, tráfico y restauración real. No declarar la seguridad certificada ni marcar 16.2 como cerrada antes de verificar esos requisitos.

## Comunicación responsable de vulnerabilidades

No abrir incidencias públicas con datos personales, claves o detalles explotables. Contactar de manera privada con el mantenedor a través de un canal que este haya confirmado y facilitar versión, variante, entorno, impacto y reproducción con datos ficticios. No se ha definido un buzón de seguridad ni plazo de respuesta oficial. Nunca enviar contraseñas ni respaldos de usuarios.

## Referencias técnicas

- Android Developers: [Auto Backup](https://developer.android.com/identity/data/autobackup).
- Android Developers: [Network Security Configuration](https://developer.android.com/privacy-and-security/security-config).
- Documentación interna: [respaldo](docs/seguridad/RESPALDO.md), [rotación de claves](docs/seguridad/ROTACION_CLAVES.md), [plan](docs/PLAN.html).

## Dependencias (16.5)

El inventario Maven resuelto de FOSS y Play release y la puerta OSV se documentan en [CALIDAD_16_5](docs/release/CALIDAD_16_5.md). Las salidas no cero bloquean release; ningún resultado de escaneo real ha sido obtenido con este acumulado. El SBOM parcial de coordenadas no sustituye la inspección de binarios nativos, el APK ni la revisión de licencias.
