# Progreso privado · 17.16

## Modelo y persistencia

- Migración aditiva SQLDelight 7→8 (`7.sqm`), referencia `8.db` creada desde la referencia 7 mediante SQLite. No cambia las diez tablas previas. En Android se emplea el driver SQLCipher compartido y su clave del Keystore existente. No se abre otra base privada ni se añade dependencia.
- `memoria_exploracion`: primera y última visita registrada explícitamente por ID de contenido y tipo (acontecimiento o lectura). Se conservan mínimos y máximos si el reloj cambia.
- `memoria_marcador`: un favorito por ID y tipo; quitar es idempotente.
- `memoria_intento`: un resultado por ID de intento, ID de actividad, instante, aciertos y total (1–1000). Repetir la misma carga no duplica el intento; un conflicto de ID se rechaza.
- `memoria_sello`: un sello por ID, instante inicial inmutable en repeticiones. Los criterios para otorgar premios se implementarán en las fases de actividades y pasaporte; no se otorgan premios ficticios ahora.
- Los IDs no dependen de la versión del catálogo. Se conservan aun si un contenido se retira; una lista pública futura solo debe resolver IDs que continúen autorizados. No se registran respuestas libres, nombres, ubicación ni telemetría.
- `RepositorioProgresoMemoria` define operaciones suspendidas; `RepositorioProgresoSql` ejecuta E/S y usa transacciones para lectura consistente, exploración, intentos y borrado. La UI provisional recibe la interfaz mediante el componente de app y actualiza su estado después de cada operación. Marca exploraciones por acción explícita, no por desplazar la pantalla. Borrado exclusivo de progreso con confirmación. No garantiza borrado forense de páginas o copias previas.

## Respaldo y compatibilidad

El archivo `.cdbak` exportado desde Perfil incorpora las cuatro tablas adicionales, con el mismo cifrado AES-GCM de 16.1. El lector nuevo admite el prefijo histórico de diez tablas seguido del terminador AEAD válido; en ese caso conserva el progreso destino, porque la copia antigua no contenía progreso. Una copia nueva sustituye también las cuatro tablas. Un lector antiguo no admite la extensión y debe rechazarla. Un prefijo truncado o una extensión parcial no es una copia antigua: falla la autenticación o la estructura y se revierte la transacción. No se implementa exportación independiente del progreso en claro ni sincronización externa. El límite global de 160 MiB/300.000 registros de 16.1 sigue vigente. Se mantiene la advertencia sobre sustitución de datos y selección de almacenamiento. Ver `docs/seguridad/RESPALDO.md`.

## Validación y pendientes

Ejecutadas 8 pruebas nuevas SQLite/Python (138 acumuladas de Memoria), 8 comprobaciones aisladas del dominio Kotlin/JVM y auditoría estática de seguridad. Las pruebas SQLite ejecutan SQL real de migración y consultas: preservación de filas previas, equivalencia de la referencia, deduplicación, reloj regresivo, restricciones y rollback del borrado. No equivalen a pruebas SQLDelight generadas ni cifrado SQLCipher. Pruebas JDBC escritas para migración y repositorio, restauración nueva y restauración de copia antigua/truncada. Gradle no se ejecutó: el wrapper no pudo resolver services.gradle.org al descargar 9.5.0. Pendientes generación SQLDelight, compilación Compose, JDBC, migración SQLCipher y respaldo entre dispositivos, pruebas visuales y autorización editorial. El catálogo público continúa vacío. El progreso de lecturas, intentos y sellos dispone de API y tablas; sus pantallas definitivas quedan para microfases posteriores. No se acredita una fase adicional.
