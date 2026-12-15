# 17.21 — Biblioteca y buscador (implementación parcial)

La biblioteca consulta exclusivamente el catálogo público offline. Busca por título, referencia APA, autor, publicación, DOI y afirmaciones o acontecimientos documentados. Normaliza mayúsculas y tildes, combina palabras y permite filtrar por autor, año (incluido sin año), tipo y territorio. El territorio se refiere al acontecimiento documentado, no al lugar de publicación. Conserva filtros, ficha expandida y posición mediante estado guardable.

Las fichas muestran metadatos y referencias APA copiables, vínculos a afirmaciones respaldadas y aprobadas, papel de la evidencia y localizador. El detalle histórico abre una fuente por su ID y la biblioteca abre acontecimientos; el retorno usa la pila interna. El esquema actual carece de síntesis independientes de cada publicación: las afirmaciones vinculadas se identifican como tales, no como resúmenes de la obra. El catálogo público sigue vacío por falta de autorización final.

Solo se ofrecen URLs originales HTTPS aprobadas, con dominio visible y confirmación antes de abrir una aplicación externa; no se crean URLs a partir del DOI, ni se descargan copias, ni se incluye visor web. No se comprueba disponibilidad remota ni se garantiza el destino de redirecciones del navegador. La consulta y copia de referencias funcionan localmente.

## Verificación

- 23 comprobaciones Kotlin/JVM aisladas del modelo aprobadas, incluidas nueve URLs inválidas.
- Ocho pruebas estáticas nuevas aprobadas. Suite de Memoria: 169/178, una falla y ocho errores por ausencia de archivos del proyecto base. Las nueve pruebas adicionales de auditoría de seguridad tampoco se pueden ejecutar sin los archivos originales.
- Dos pruebas Compose instrumentadas escritas, pendientes de compilación y ejecución. No se acredita una fase adicional sin Gradle, Android y revisión editorial.

Siguiente: 17.22 — Rutas y reflexiones.
