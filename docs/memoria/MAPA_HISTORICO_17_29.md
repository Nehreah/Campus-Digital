# 17.29 — Mapa histórico y archivo visual

Estado: implementación parcial. No acredita release ni autoriza la publicación de material histórico.

## Integración

`historia/archivo` abre el índice de lugares documentados y las comparaciones visuales. Los filtros de territorio, el ID seleccionado y el estado de desplazamiento son temporales/guardados por Compose, sin añadir un registro de visitas. El detalle histórico se abre por ID canónico y vuelve a Archivo. No hay geocodificación por nombre, rutas obligatorias ni solicitudes de permisos.

La función `MapaHistoricoCampus` en :feature:campus reutiliza `cargarMapa` y `estiloLocal` de Campus, con la verificación del paquete PMTiles, fuente GeoJSON de puntos históricos y capa de círculos diferenciada. La cobertura se limita a la cabecera del archivo, no se añaden teselas externas. Cartografía contemporánea, no reconstrucción del pasado. Los lugares externos o sin coordenadas se consultan por índice. Si faltan teselas o falla su carga se mantiene el índice. Los toques sobre puntos superpuestos se resuelven por el índice, sin elección arbitraria. No se reutilizan la ubicación personal ni los controles de ruta de Campus. La dependencia :feature:historia → :feature:campus no añade una dependencia remota directa; revisar locks del proyecto completo.

## Comparaciones fotográficas

`ParVisualRevisado` define un par explícito por ID, lugar, dos IDs de medios, años crecientes, fuente, localizador y fundamento. Los dos medios deben estar autorizados, referirse a acontecimientos vinculados al mismo lugar, contar con derechos/atribución y tener hashes distintos. Los años son declaraciones editoriales sobre la imagen, no fechas inferidas a partir de los acontecimientos. El registro de pares y los hashes de distribución están vacíos hasta revisión humana; no se modifica el esquema canónico ni el catálogo público. Los créditos, descripción alternativa, fecha y APA se presentan por separado para cada imagen. El renderizador, cuando se autorice, lee únicamente assets WebP bajo memoria/medios, verifica el SHA-256, dimensiones, formato y límite de 600 KiB antes de decodificar. El hash por sí solo no certifica derechos ni autenticidad. No se usan imágenes inventadas ni externas. No se han incorporado fotos ni teselas.

## Verificación

- 34 comprobaciones Kotlin aisladas, con datos sintéticos no incluidos en el catálogo, en `tools/memoria-build/TestMapaHistorico.kt`.
- 8 contratos estáticos aprobados; suite 233/242 (nueve incidencias por base incompleta: ocho de progreso privado, una de integración de navegación).
- Dos pruebas instrumentadas escritas, no compiladas ni ejecutadas: índice sin coordenadas y estado vacío. Pendientes además mapa nativo, fallos de inicialización/gestos, ciclo de vida, superposición de marcadores, TalkBack, carga y memoria de bitmaps, modo avión, locks y revisión editorial.
- El ZIP es un overlay de modificaciones, no un proyecto autónomo; no contiene wrapper, settings ni dependencias completas. No se acredita otra fase (59/121).

Siguiente desarrollo: 17.30 — Juegos adicionales I (fragmentos, adivina la época, historias paralelas).
