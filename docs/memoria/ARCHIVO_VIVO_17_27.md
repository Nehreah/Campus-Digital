# Archivo vivo y Pasaporte · 17.27

El Pasaporte sustituye la vista provisional mediante un destino integrado en el grafo de Memoria. La colección se divide por tipo: acontecimientos y capítulos generales. Los registros de exploración y favoritos son los de 17.16; no hay escritura al abrir, desplazar o consultar. La marca explícita en Atlas/detalle y la lectura opcional de 17.22 son las únicas entradas de hallazgos. Un favorito solo no equivale a un hallazgo. No se crean registros de intentos de minijuegos.

## Reglas de sellos

| ID estable | Criterio para registro voluntario |
|---|---|
| `sello_archivo_primer_hallazgo` | Un acontecimiento actualmente autorizado, marcado como explorado |
| `sello_archivo_primera_lectura` | Un capítulo general marcado como leído |
| `sello_archivo_cruce` | Al menos un acontecimiento y un capítulo registrados |

Son tres criterios iniciales definidos para esta implementación, sin puntuaciones, rachas, clasificaciones, acceso restringido ni obligación de reclamarlos. Se reevalúan contra el progreso actual al pulsar el botón; las escrituras usan el `INSERT OR IGNORE` existente, que conserva el instante inicial. Los sellos conocidos ya obtenidos se conservan incluso si cambia el catálogo. No se exponen metadatos de IDs retirados, desconocidos o ambiguos, ni se otorgan sellos nuevos a partir de ellos. El catálogo público sigue vacío; los capítulos pedagógicos siguen accesibles. La colección histórica no distribuye imágenes.

El acceso a detalle histórico y Lecturas desde Pasaporte retorna a Pasaporte. El borrado pide confirmación y usa la transacción previa de las cuatro tablas de progreso, sin borrar datos académicos ni respaldos exportados. No hay almacenamiento nuevo, red, telemetría ni cambios de esquema. Ante fallo de catálogo se ocultan piezas históricas, pero se mantiene la consulta de lecturas y las operaciones sobre progreso si la base está disponible.

## Validación

28 comprobaciones Kotlin/JVM con datos sintéticos y repositorio en memoria; ocho contratos estáticos Python. Suite acumulada 217/226, con nueve incidencias de archivos base ausentes (ocho errores por falta de la referencia SQLite 7 y una auditoría de integración). Se escribieron dos pruebas instrumentadas de navegación y cancelación del borrado. No se ha compilado ni ejecutado Android, SQLDelight o SQLCipher; quedan TalkBack, restauración, ejecución de instrumentación y prueba de concurrencia entre reclamación y borrado (la lectura y la escritura del sello son operaciones separadas, aunque la UI serializa sus propias acciones). No se acredita una microfase adicional. La autorización editorial sigue pendiente.

Siguiente: 17.28 — Cronología comparada y constelación.
