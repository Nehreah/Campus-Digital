# ADR 0005 — Persistencia local y sincronización no bloqueante

**Estado:** requisito aceptado por el usuario; implementación y acreditación pendientes donde no exista soporte comprobado.

## Decisión

CampusDigital adopta una arquitectura **local-first**: la fuente de verdad de la interfaz es el almacenamiento persistente del dispositivo. Internet se utiliza para actualizar información pública y para operaciones inherentemente remotas; nunca constituye un requisito de arranque, consulta o edición de datos locales. No se introduce un servidor central de perfiles ni se modifica la privacidad vigente.

## Contrato por módulo

| Módulo | Sin conexión | Al recuperar conexión |
|---|---|---|
| Noticias, avisos y alertas | Último feed válido, incluso tras cerrar y reiniciar la app; imágenes ya disponibles y estado de vigencia. | Consulta condicional y descarga firmada según M9; conserva el feed anterior si falla. |
| Horario | Paquete incluido inicialmente y último horario válido instalado, por periodo; bloques manuales locales. | Actualización de paquetes públicos por periodo sin reinstalar la app; conservar ajustes manuales y periodos previos. |
| Perfil, historial, tareas y progreso | Lectura y edición privadas persistentes; recordatorios locales. | Sin envío automático de datos personales. |
| Campus y Memoria | Catálogos, búsqueda, mapas instalados, rutas, lecturas y juegos autorizados locales. | Solo paquetes públicos versionados que hayan sido habilitados; no se descargan borradores retenidos. |
| Objetos perdidos y enlaces externos | Última información pública válida, si existe; consulta de datos locales. | Acciones realmente remotas según sus contratos existentes; no simular éxito offline. |
| Actualización del APK | Uso normal de la versión instalada. | Comprobación y descarga conforme a M10; la app no exige actualizar para acceder a datos locales. |

## Reglas de almacenamiento y actualización

1. Cargar inmediatamente desde base/archivos persistentes; no depender de la RAM, caché evictable ni de una petición HTTP para mostrar contenido. Conservar el paquete inicial cuando exista. Si no hay datos previos, mostrar estado vacío local y permitir continuar.
2. Separar datos públicos versionados de los datos privados cifrados con SQLCipher/Keystore. No reemplazar bloques manuales, tareas, historial, favoritos o progreso al actualizar catálogos. Un horario público no exige enviar código, nombre, matrícula ni selección de materias a un servidor: la asociación se hace localmente.
3. Actualizar en segundo plano al existir red y ofrecer actualización manual no bloqueante. WorkManager con restricciones de conectividad, deduplicación de trabajos y reintento con espera creciente; Android puede diferir su ejecución. No forzar una consulta al abrir cada pantalla ni mantener conexiones permanentes. Respetar preferencias de Wi-Fi para descargas grandes.
4. Validar HTTPS, firma de manifiesto, esquema, periodo, versión monotónica y hashes/tamaños de archivos antes de activar una nueva versión. Descarga temporal y activación atómica o transaccional; ante error, interrupción, disco lleno, versión inferior o contenido inválido, conservar la última versión válida. No avanzar la versión ni el ETag confirmado antes de activar la descarga válida. Una respuesta 304 conserva los datos.
5. Mostrar fecha de última actualización exitosa y estado de conexión/desactualización sin ocultar contenido por una desconexión. Las alertas vencidas deben identificarse como tales y no emitir nuevas notificaciones. Las revocaciones verificadas prevalecen sobre la conservación del contenido; no resucitar elementos retirados.
6. Las acciones remotas no confirmadas no se consideran realizadas. Solo si el contrato del módulo admite una cola local, usar operaciones idempotentes con estado visible y reintentos; no enviar información personal sin autorización.
7. Al limpiar cachés regenerables o actualizar el APK, conservar los datos persistentes y migrarlos. El borrado de datos por el usuario y la desinstalación son casos distintos; no garantizar recuperación sin respaldo. Mantener el presupuesto del APK de 25 MiB y medir aparte el espacio de paquetes descargados.

## Criterios de aceptación previos a publicación

- Instalación limpia y arranque en modo avión: paquete inicial utilizable cuando exista, perfil y funciones locales operativos sin espera de red.
- Descargar una noticia y un horario, cerrar el proceso, reiniciar y abrir en modo avión: mismos datos y fechas de actualización; ajustes manuales preservados.
- Cambiar el feed/horario remoto mientras el dispositivo está offline: no cambia el contenido local. Al recuperar red, una actualización válida se activa sin bloquear la lectura y persiste tras otro reinicio.
- Simular HTTP 304, timeout, pérdida de conexión durante descarga, firma/hash inválidos, regresión de versión, periodo incorrecto y disco lleno: conservar versión local íntegra; no duplicar avisos ni modificar datos privados.
- Actualizar horario público de un semestre: no perder horarios de otros periodos, tareas, bloques manuales ni matrícula local; señalar inconsistencias para revisión sin borrar datos privados.
- Comprobar actualizaciones de APK y migraciones, limpieza de caché, funcionamiento en modo avión y ausencia de tráfico de datos personales; medir apertura local y presupuesto de tamaño release.

## Impacto y estado

El plan 8.10 ya prescribe conservar el último feed firmado válido; M6 documenta el horario empaquetado durante la compilación. El requisito nuevo amplía el horario a actualización de datos en ejecución y hace explícita la política transversal. No se presume un endpoint, un paquete firmado de horario operativo ni persistencia verificada para los módulos cuyo código base no está en este ZIP de modificaciones. Los nombres de los contratos, la infraestructura concreta y la cadencia fina de sincronización se resolverán al integrar el proyecto completo. Esta anotación no añade una microfase ni acredita pruebas: debe revisarse en M6/M9/M10 y en las verificaciones globales 16.3–16.6 y 7.1.
