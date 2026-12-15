# Acumulado 06 — Horarios y noticias independientes, local-first

## Almacenamiento
El horario y las noticias son **dos módulos y dos archivos locales independientes**. Cada semestre tiene un archivo adicional propio. No se modifica el formato remoto: horario conserva manifiesto, firma y tabla separados; noticias conserva feed JSON y su firma separados. Se unifican únicamente los componentes de cada actualización en su archivo activo privado.

```text
filesDir/
  feed_cache/
    feed.activo
    img/<sha256>.webp
  horarios_cache/
    II-2026/horario.activo
    I-2027/horario.activo
```

- Los horarios que trae el APK mantienen su formato `assets/horarios/<periodo>/manifiesto.json` y `bloques.json`.
- Una descarga se valida, se prepara en un temporal del mismo directorio, se sincroniza y se activa con movimiento atómico. Se suprime el fallback que escribía encima del fichero activo. Si falla la escritura, se informa del fallo; se mantiene el último archivo activo. No se certifica supervivencia ante pérdida eléctrica completa sin prueba de dispositivo y filesystem.
- Se conserva la compatibilidad de lectura de los archivos separados antiguos si aún no hay archivo activo. Si un nuevo archivo activo está alterado, no se reactiva automáticamente el legado (evita degradaciones). Horario conserva la copia del APK como respaldo.
- Las lecturas verifican firma, hash cuando corresponde, periodo y límites de tamaño. El ETag queda asociado a su origen; no se envía a otro espejo. Se serializan actualizaciones dentro de cada sincronizador mediante Mutex y se ejecutan operaciones de disco/red fuera del hilo UI. No se mezcla una actualización de noticias con una de horario.
- Se evita una versión de horario inferior al cache vigente o al paquete del APK, y se rechaza la misma versión con tabla distinta. Se conserva la versión instalada de cada periodo y no se reescriben los bloques manuales. Noticias conserva la política de versiones estrictamente crecientes ya existente. Los timestamps se guardan como metadatos locales, pero no se han expuesto aún en todas las pantallas.
- Si un semestre no tiene paquete público, Carrera > Ver horario permite crear, visualizar y quitar los bloques manuales asociados a sus asignaturas, sin inventar datos oficiales.
- Noticias conserva su sincronización existente independiente. Las imágenes descargadas se guardan por hash y no se sincronizan junto con los horarios.

## Configuración de actualizaciones
`app/src/main/assets/horarios/configuracion_remota.json` es independiente de FeedApp. Su valor inicial es deshabilitado: el código recibido solo contiene URLs de ejemplo para este módulo y no hay origen editorial ni claves de producción confirmadas. No se inventan. Para habilitarlo, el responsable debe configurar el campo habilitado=true, una lista de los orígenes HTTPS reales y el mapa claves_hex con las claves públicas Ed25519 reales (32 bytes hex); conservar las claves privadas fuera de la app y generar los paquetes firmados mediante las herramientas existentes. No reutilizar claves de ejemplo. Los endpoints esperados son /horarios/<periodo>/manifiesto.json, /manifiesto.json.sig y /bloques.json bajo cada origen. La opción Actualizar horario aparece en Carrera cuando la configuración es válida y no elimina el horario mientras descarga. Los orígenes de noticias se mantienen sin cambios; su estado de producción debe comprobarse por separado. El horario incluye solo consulta local mientras no haya configuración editorial.

En este acumulado no se incorpora trabajo periódico de horarios por WorkManager: queda como paso siguiente tras confirmar endpoint y política de periodos. El trabajo periódico existente de noticias no se reemplaza. Tampoco se modifica el filtro de caducidad global del feed ni se certifica la presentación de noticias vencidas. No se contactaron servidores reales.

## Comprobaciones
- 16 pruebas Python de integración, 34 de auditoría release, 21 cartográficas y 13 de calidad: 84 aprobadas. Los cuatro tests de integración añadidos inspeccionan contratos de fuente y de configuración, no ejecutan Android.
- Pruebas Kotlin nuevas para interrupción de escritura, independencia de módulos/periodos, lectura acotada, conservación tras reapertura, conflicto de versión, origen deshabilitado y modo manual sin paquete. Las pruebas Kotlin no pudieron ejecutarse sin Gradle/SDK; el bloqueo del acumulado 05 continúa.
- El preflight de fuentes está completo; todavía no hay APK compilada ni pruebas en dispositivo. Probar corte de red, cierre forzado, actualización de un solo paquete, datos manuales entre reinicios, cambio de periodo, 304 de cada origen, almacenamiento lleno y migración de caché legada.
- No hay cambios en mapa, grafo, cifrado de datos personales ni autorización de Memoria.
