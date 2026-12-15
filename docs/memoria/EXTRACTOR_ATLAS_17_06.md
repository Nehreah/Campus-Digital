# 17.06 — Extracción reproducible del atlas

**Estado:** borrador editorial; prohibido utilizarlo como catálogo público o como prueba de la exactitud histórica de sus contenidos. Fuente única: `content/memoria/borradores/atlas_historico.html`, idéntica al atlas horizontal entregado. SHA-256: `4f714c4b0ed1be77c3c7d4429ef51543267fb28661dc1a0ad949ed2181ca1565`. El original no se modifica.

## Archivos y comandos

Desde la raíz, con Python 3.8+ (biblioteca estándar):

```sh
python tools/memoria-build/extraer_atlas.py --comprobar
python -m unittest discover -s tools/memoria-build -p test_extraer_atlas.py
# Solo para regenerar las salidas de extracción, nunca para editar el contenido revisado:
python tools/memoria-build/extraer_atlas.py
# Prueba aislada con kotlinc y java instalados:
python tools/memoria-build/verificar_catalogo_jvm.py
```

- `content/memoria/editorial/ids_atlas_v1.json`: registro persistente de identidades. No regenerarlo cuando cambia el orden, título o fecha. Los IDs `hito_001` a `hito_050` y alias `atlas_v1_allEvents_001` a `atlas_v1_allEvents_050` se asignan una sola vez a partir de la edición base. No había IDs históricos persistentes en los objetos JavaScript: `ev-${h}-${i}` depende del filtro y no sirve como identificador. Los alias son nuevos anclajes de migración, no IDs DOM originales. La huella de territorio/fecha/título permite conciliar reordenamientos y obliga a revisar manualmente una corrección de identidad sin reasignar IDs. No se permiten altas o bajas silenciosas en esta extracción de la versión 1.
- `catalogo_borrador.json`: proyección de trabajo con los campos del modelo 17.05 e IDs como cadenas. No es aún un formato de serialización de producción. Las citas completas originales se conservan provisionalmente como título y referencia sin descomponer autores, tipo, DOI o año; deberán normalizarse en la revisión documental.
- `inventario_atlas.json`: trazabilidad, fuentes originales, metadatos de 14 fichas (incluidas sus notas de discrepancias y enlaces originales), categorías, capítulos, referencias e incidencias. No incorpora los textos completos de las fichas al JSON ni altera los HTML. Sin fotos ni recursos de derechos pendientes.

## Resultado

| Entidad | Total |
|---|---:|
| América Latina | 22 |
| Colombia | 15 |
| Cali / Univalle | 13 |
| Acontecimientos | 50 |
| Afirmaciones de hecho | 50 |
| Afirmaciones interpretativas | 50 |
| Referencias bibliográficas del atlas | 45 |
| Referencias usadas por la cronología | 41 |
| Asociaciones documentales pendientes | 86 |
| Alias persistentes | 50 |
| Fichas de lectura inventariadas | 14 |

Se extraen exclusivamente literales JSON mediante `HTMLParser` y `JSONDecoder`, sin ejecutar scripts, abrir enlaces ni descargar contenido. Se contrastan las 45 referencias del literal `sources` con las entradas visibles del HTML. Se rechazan duplicados, referencias rotas, mapas ambiguos y divergencias entre esas dos representaciones. El texto de hechos e interpretaciones se preserva como borrador. Las referencias asociadas al hecho se modelan provisionalmente con papel `CONTEXTUALIZA`, sin afirmar que respalden el hecho ni la interpretación. Todos los registros llevan estado `PENDIENTE` y no se incluyen en assets del APK.

Las fechas exactas, parciales y los intervalos conservan sus etiquetas originales. Dos casos con final expresado como década quedan con inicio conocido, `aproximada=true`, sin fin estructurado, y se registran como incidencias. No se inventan años ni días. La etiqueta completa debe seguir visible en la futura interfaz.

## Continuidad editorial

Las salidas son reproducibles y la comprobación detecta diferencias byte a byte. El mapa se conserva en control de versiones. Las próximas revisiones deben producir una capa editorial separada o un catálogo revisado distinto; no editar las salidas generadas, ya que una regeneración las reemplaza. No se comprueba la disponibilidad de las URLs, exactitud de los relatos, atribuciones, derechos ni APA. Las fases 17.07–17.14 deben verificar cada afirmación y cada referencia. 17.07 comienza con el ámbito Cali/Univalle. M16 sigue diferido.
