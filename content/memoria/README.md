# Memoria — material editorial de trabajo

`borradores/atlas_historico.html` es el atlas de partida, no un catálogo de hechos certificados ni un recurso del APK. No publicar ni distribuir públicamente sin revisar referencias, derechos de fotografías y datos personales. El artículo original se mantiene fuera del repositorio; su esquema interpretativo se recoge en el plan, sin importar transcripciones.

En M17.06 extraer los 50 registros, 14 fichas y fuentes con un parser sin ejecutar HTML. Normalizar y auditar en 17.07–17.14. Ninguna entrada pendiente entra a producción. No copiar imágenes del mockup como documentos históricos. Ver `../../docs/PLAN.html`.

El modelo editorial del Zorrito Cañero está en `fox/` (SVG y WebP de trabajo, hoja maestra, silueta, paleta y manifiesto). Solo los VectorDrawable se empaquetan desde `:feature:historia`. Véase [guía artística 17.03](../../docs/memoria/ZORRITO_EDITORIAL_17_03.md). Los diseños requieren aprobación visual antes de publicación.

La adaptación pixel de 17.04 se encuentra en `fox/pixel/`: 20 frames originales de 48 px, manifiesto y hoja de revisión. Solo las cuatro hojas `drawable-nodpi` van a Android. Véase [guía pixel 17.04](../../docs/memoria/ZORRITO_PIXEL_17_04.md).

El [esquema canónico v1](../../docs/memoria/ESQUEMA_CANONICO_17_05.md) vive en los módulos Kotlin comunes; no hay aún un catálogo público ni una serialización definitiva. El material editorial pendiente no se empaqueta.

La revisión [17.07](../../docs/memoria/REVISION_LOCAL_17_07.md) se almacena en `editorial/revision_17_07.json` como capa vinculada a la extracción, no como edición del borrador generado. El combinador conserva los alias y no genera recursos del APK.

La [17.08](../../docs/memoria/REVISION_LOCAL_17_08.md) agrega `editorial/revision_17_08.json`, vinculada por hashes al resultado y archivo de 17.07. El comando `revision_editorial.py --revision-17-08` compone ambas capas sin modificar la extracción ni empaquetar contenido pendiente.

La [17.09](../../docs/memoria/REVISION_COLOMBIA_17_09.md) incorpora la capa `editorial/revision_17_09.json`. Ejecutar `python tools/memoria-build/revision_editorial.py --revision-17-09` desde la raíz. No genera contenido público.

La [17.10](../../docs/memoria/REVISION_COLOMBIA_17_10.md) cierra la revisión provisional de los hitos nacionales. La [17.11](../../docs/memoria/REVISION_LATAM_17_11.md) añade siete hitos regionales; ejecutar `python tools/memoria-build/revision_editorial.py --revision-17-11`. La lectura complementaria `editorial/lectura_financiacion_ley30.json` enlaza cinco hitos y permanece pendiente de revisión e integración en el catálogo de lecturas; no empaquetar como contenido público.

La [17.12](../../docs/memoria/REVISION_LATAM_17_12.md) cierra la revisión provisional de los 22 hitos regionales y añade la auditoría preliminar de 14 fichas (`editorial/auditoria_lecturas_17_12.json`). Ejecutar `python tools/memoria-build/revision_editorial.py --revision-17-12`. Los enlaces preferentes de consulta no sustituyen la trazabilidad de los originales. El catálogo y las lecturas no son publicables.

La [17.14](../../docs/memoria/PIPELINE_MULTIMEDIA_17_14.md) incorpora `multimedia/registro.json` y `multimedia/manifiesto_revision.json`. Tres recursos históricos retenidos; el ZIP de revisión generado localmente contiene 11 vectores y cuatro hojas de sprites ya existentes. No distribuir como catálogo público; el pipeline nunca escribe assets Android.
