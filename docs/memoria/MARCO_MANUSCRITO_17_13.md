# 17.13 — Marco del manuscrito

Fuente de trabajo: `Revisión articulo.odt`, consultado localmente. El hash de la fuente y el del catálogo 17.12 están en `content/memoria/editorial/marco_manuscrito_17_13.json`. El ODT no se redistribuye. Las atribuciones teóricas son las indicadas por el manuscrito; no equivalen a una consulta independiente de las obras citadas.

## Organización conceptual

| Código | Categoría | Papel |
|---|---|---|
| E | Espacio vital | Inicial: entorno material, social, simbólico y temporal. |
| I | Identidad | Inicial: relación consigo mismo, otras personas y entorno. |
| M | Motivaciones | Inicial: valores, experiencias y razones de la acción. |
| P | Participación | Inicial: prácticas cotidianas y colectivas. |
| Z | Problemáticas | Emergente: tensiones de organización, continuidad y pertenencia. |
| — | Narrativa | Transversal: producción de significado y memoria; no sexta categoría de codificación. |

La noción de alteractivista se contextualiza como propuesta interpretativa del manuscrito, no como etiqueta universal del estudiantado. El JSON contiene seis rutas, cada una con tres preguntas, una actividad de contraste documental y un criterio de reflexión. Los 18 vínculos son propuestas didácticas pendientes, no afirmaciones causales. Las rutas M y Z enlazan la lectura de financiación de la Ley 30 sin cambiarla. Se conservan íntegros los 50 hitos, 100 afirmaciones, evidencias y alias de la capa anterior.

## Método y ética

El estudio se presenta como cualitativo, exploratorio-descriptivo, con cuatro entrevistas semiestructuradas y muestreo no probabilístico intencional. Sus resultados no representan la población universitaria ni prueban efectos causales. El manuscrito menciona 2018, 2019 y 2021 en metodología, y 2018, 2020 y 2021 en ética: se conserva la discrepancia pendiente de confirmación.

Cinco síntesis de resultados, redactadas sin citas textuales ni datos personales, permanecen retenidas. No se incluyen testimonios, nombres, seudónimos, códigos de entrevista, grabaciones ni detalles biográficos. El consentimiento para investigar no demuestra permiso para difundir en una app. Cualquier testimonio futuro exige autorización específica, revisión de riesgo de reidentificación y aprobación editorial; hasta entonces la lista de testimonios permanece vacía.

## Integración y verificación

`tools/memoria-build/marco_manuscrito.py` combina la capa con el catálogo 17.12 únicamente si coincide el SHA-256 canónico y se mantienen las referencias, roles y estados editoriales. Las síntesis de estudio y rutas permanecen en el archivo auxiliar, separadas de los hechos históricos. El catálogo resultante añade una fuente pendiente, seis conceptos y 18 vínculos. No se copia al APK.

Ejecutar desde `tools/memoria-build`:

```sh
python marco_manuscrito.py
python -m unittest discover -p 'test_*.py'
python verificar_catalogo_jvm.py --revision-17-13
```

Resultados: 100 pruebas Python aprobadas (11 nuevas); validador Kotlin/JVM aislado válido, 50 alias y 162 incidencias de publicación esperadas.

Pendientes: confirmación de la autoría y de los periodos, consulta directa de las obras teóricas, autorización editorial y de difusión, serialización de producción e interfaz Android. No se acredita la fase ni se levantan los bloqueos previos.

## Ampliación 17.13 — Problemáticas organizativas

La dimensión Z incluye ahora cuatro ejes en `ampliacionProblematicas`, dentro del mismo JSON editorial: fragmentación y falta de organización; caudillismo y personalización del liderazgo; falta de relevo generacional y memoria organizativa; despotismo ilustrado como analogía del paternalismo. Cada eje contiene una explicación, un riesgo hipotético, un criterio de contraste documental y una pregunta de reflexión. Se añade una actividad de caso ficticio con criterio de evaluación.

El primero sintetiza la fragmentación y discontinuidad descritas en el manuscrito (Análisis: Problemáticas; Discusiones). Los otros tres se incorporan como hipótesis de ampliación aportadas por el usuario, no como resultados de las entrevistas. El liderazgo no equivale a caudillismo ni la representación a paternalismo; la analogía con el despotismo ilustrado no identifica al movimiento con un régimen histórico. No se atribuyen conductas a dirigentes concretos. No se incluyen testimonios. Todos los ejes están retenidos y no son publicables; el catálogo histórico canónico y la ficha de Ley 30 no se alteran. La futura interfaz de rutas debe leer esta ampliación por su `conceptoId`.

Verificación de la ampliación: 105 pruebas Python superadas (cinco adicionales). El catálogo canónico conserva los mismos datos; la ampliación es auxiliar y su renderizado en Android sigue pendiente.

## Profundización: caudillismo, protagonismo y trabajo invisible

El eje `z_caudillismo` incluye el subapartado estructurado `reconocimiento`. La hipótesis aportada por el usuario examina cómo la búsqueda de reconocimiento personal puede anteponerse a las necesidades colectivas, privilegiando espacios visibles frente a labores sin exposición. Se distingue la presencia en asambleas de la participación efectiva en comisiones, preparación, seguimiento y ejecución de acuerdos. Se estudian como riesgos la sobrecarga del trabajo invisible y la discontinuidad.

La comparación entre asistencia y cumplimiento debe considerar horarios, responsabilidades académicas, empleo, cuidados, accesibilidad y recursos. No se diagnostican rasgos personales ni se infieren motivos exclusivamente a partir de la presencia o ausencia. Se añaden cuatro criterios de contraste y tres preguntas específicas, y se amplía el caso ficticio. La hipótesis continúa retenida y no publicable; no se presenta como resultado de las entrevistas.
