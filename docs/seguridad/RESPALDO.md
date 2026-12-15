# Respaldo cifrado · 16.1

Perfil → Copias de seguridad permite exportar un `.cdbak` y restaurarlo sin red mediante Storage Access Framework. Para migrar, crea un perfil provisional en el dispositivo nuevo y usa Restaurar. Se requiere una frase de 12–256 caracteres, con confirmación al exportar. Una frase olvidada no se recupera. El selector puede ofrecer proveedores de almacenamiento remotos; CampusDigital no realiza envíos automáticos.

## Alcance y límites

- Incluye las catorce tablas privadas del esquema SQLDelight 8: las diez originales (perfil, periodos, programas, matrículas, asignaturas, tareas, compañeros, anexos y sus fragmentos) y cuatro de progreso de Memoria.
- No incluye Keystore, archivos SQLCipher originales, cachés públicas, tokens, preferencias DataStore, horario manual ni preferencias de feed. Las preferencias independientes existentes en el dispositivo destino no se sustituyen. No es una copia integral de Android.
- Restaurar reemplaza las catorce tablas, no fusiona. Un archivo antiguo de diez tablas conserva el progreso local de Memoria. Requiere confirmación. Se verifica el formato, relaciones, tipos y límites de anexos dentro de una transacción; se exige el terminador autenticado antes de confirmar. Una excepción antes de la confirmación revierte los cambios. Se intenta reconstruir las alarmas vigentes después de confirmar; si falla, revisar recordatorios. No se garantiza recuperar datos si el sistema mata el proceso después de confirmar pero antes de mostrar el resultado.
- Se lee/escribe por registros; no se crea un archivo intermedio en claro. Límite inicial: 160 MiB de registros cifrados, 300.000 registros incluido el terminador, 512 KiB por registro, 128 KiB por texto y 256 KiB por fragmento. Las cuotas de anexos existentes se mantienen. Los archivos incompletos deben eliminarse manualmente.

## Formato v1

Cabecera de 32 bytes: 8 de magia/versión, sal aleatoria de 16 y prefijo de nonce aleatorio de 8. PBKDF2-HMAC-SHA256 con 600.000 iteraciones produce clave AES-256; AES-GCM con etiqueta de 128 bits autentica cada registro, su índice y la cabecera. Nonce = prefijo aleatorio + índice de 32 bits. Longitud de trama de 32 bits big endian; registros de tabla, fila y fin de tabla con contrato tipado, y trama vacía final autenticada. Se rechazan tramas fuera de límites, cambios de orden, truncamientos y bytes posteriores al terminador. No se ejecuta SQL procedente del archivo. El contenedor criptográfico v1 se mantiene. Desde 17.16, el contenido lógico del esquema 8 extiende las diez tablas originales con cuatro tablas; el lector reconoce una copia antigua únicamente por el terminador AEAD válido tras la décima tabla. Un lector antiguo rechaza copias nuevas. Los esquemas futuros requieren migrador explícito.

No se guarda la frase en preferencias ni en el estado salvable de Compose. Se limpia el arreglo de caracteres y la clave derivada en la medida que permite la JVM; no se promete borrado total de copias en memoria. No se registra información privada. El contenedor revela tamaño aproximado y distribución de tamaños de registros, no sus valores. No existe protección contra ataques de diccionario con frases débiles ni auditoría criptográfica independiente.

## Pruebas

Ejecutar `./gradlew :core:security:testDebugUnitTest :core:database:testDebugUnitTest :app:assembleFossDebug`. En dos dispositivos/emuladores, comprobar exportación con anexos, restauración, frase incorrecta, archivo truncado, cancelación, rotación, falta de espacio y avisos reprogramados. Verificar que no se cree una copia privada en claro y que el perfil y las tareas se recarguen tras restaurar. La prueba JDBC está escrita pero pendiente de Gradle; no se acredita la microfase hasta completar la migración real entre dispositivos.
