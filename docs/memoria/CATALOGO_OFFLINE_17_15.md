# 17.15 — Catálogo público offline (implementación parcial)

El catálogo editorial (50 acontecimientos, incluidos 48 hechos aprobados provisionalmente) no autoriza la publicación. La lectura de Ley 30, las hipótesis de caudillismo, relevo, paternalismo y reconocimiento personal, y el manuscrito continúan fuera de los assets. No se altera ningún archivo editorial previo.

## Flujo de autorización

1. `python tools/memoria-build/catalogo_publico.py --candidato hito_001` imprime el contenido exacto propuesto y su SHA-256, sin autorizarlo.
2. Tras revisar íntegramente título, fecha, afirmaciones, evidencia, referencias y notas de acceso, registrar manualmente `acontecimientoId`, `sha256`, `actaRevision` en `content/memoria/editorial/autorizaciones_publicas.json`. El identificador de acta debe referirse a una revisión humana real; el programa no verifica la identidad del revisor ni la autenticidad del acta.
3. Aumentar `revisionContenido` de la distribución ante cualquier cambio de contenido. Ejecutar `python tools/memoria-build/catalogo_publico.py` y revisar el diff. La revisión pública inicial es 1, con cero acontecimientos. Las pruebas crean autorizaciones ficticias solo en memoria.
4. `python tools/memoria-build/catalogo_publico.py --verificar` comprueba que el asset versionado coincide exactamente con la proyección y se ejecuta en CI. El hash vincula autorización y contenido; no es una firma digital. El APK solo recibe el asset de `feature/historia/src/main/assets/memoria/`.

La primera proyección admite hechos con respaldo aprobado, fuentes no testimoniales utilizadas, evidencias aprobadas y alias asociados. Excluye notas internas de revisión y evidencia, interpretaciones, hipótesis, testimonios, fichas de lectura y todas las familias aún no habilitadas. Las notas de acceso bibliográfico forman parte de la propuesta revisada. Los conceptos y medios requieren extender tanto la autorización como la validación de distribución antes de habilitarlos. No se considera que las 48 aprobaciones provisionales sean aprobaciones de publicación.

## Lectura y recuperación

`DecodificadorMemoria` usa el árbol JSON de Kotlin Serialization, exige campos exactos y tipos, un máximo de 2 MiB y 5000 entradas por lista, y llama al validador canónico en modo publicación. `RepositorioMemoria` expone StateFlow y serializa las cargas mediante Mutex en Dispatchers.IO. No hay WebView, servidor ni importación externa. Android usa AtomicFile en `noBackupFilesDir`, con SHA-256 local de detección de corrupción accidental. El asset más reciente sustituye la copia local; una copia más reciente se mantiene con aviso (evita regresión de versión). Para contenido diferente con misma revisión, prevalece el asset empaquetado y se informa el conflicto. Si no se puede leer ninguna fuente, se conserva el estado válido de memoria o se devuelve un error legible. Los cambios de revocación deben aumentar la revisión y distribuirse por actualización de la app; no existe revocación remota offline ni protección contra manipulación privilegiada del almacenamiento.

Búsqueda por términos normalizados, título, país, etiqueta temporal y hechos; filtros combinables por territorio, intervalo de años y concepto en el repositorio. Los filtros temáticos quedan inactivos en el catálogo v1 hasta autorizar conceptos. La pantalla provisional muestra carga/error/reintento/estado vacío, búsqueda textual y listado de hechos con referencias cuando se autoricen. Controles de filtros y navegación definitiva quedan para pantallas siguientes.

## Verificación

- 10 pruebas Python nuevas; 130 acumuladas aprobadas. Incluyen rechazo de aprobaciones provisionales, hash alterado, duplicados, falta de acta o respaldo, proyección exacta y conservación editorial.
- 6 grupos JVM aislados de repositorio y filtros aprobados con decodificador inyectado de prueba (Kotlin 1.9 y coroutines local). No se ejecutó Kotlin Serialization real ni Android AtomicFile.
- 6 pruebas Kotlin del decodificador escritas, pendientes de Gradle. Compilación Compose, pruebas reales de persistencia y revisión humana pendientes.
- Dependencia Kotlin Serialization ya presente en el proyecto; declarada directamente en core:data. No se introduce una biblioteca externa nueva.

No se incrementa el contador de microfases acreditadas. Siguiente: 17.16 — progreso privado y migración SQLCipher, integración con respaldo 16.1. M16 restante diferido al cierre.

### Acumulado 02
El exportador añade conceptos y vínculos si el evento, el hecho respaldado, la fuente, el concepto y el vínculo cumplen los estados editoriales aprobados. El SHA-256 de un candidato incluye ahora también estos registros; los candidatos anteriores deberán revisarse de nuevo. El lote de revisión se obtiene con paquete_revision.py. No es una autorización y no se empaqueta.
