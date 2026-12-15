# 17.11 — Revisión América Latina I y lectura de financiación colombiana

Consulta: 15 de diciembre de 2026. Se conserva el atlas y las capas anteriores. La aprobación es provisional, limitada al hecho redactado, y no autoriza la publicación.

| Hito | Decisión y alcance |
|---|---|
| 001 · 1906 | Fundación de la FECh; reseña de Memoria Chilena. |
| 002 · 1908 | Congreso estudiantil en Montevideo; catálogo de la revista Evolución. |
| 004 · 1918 | Reforma de Córdoba; cronología y Manifiesto Liminar de la UNC. |
| 005 · 1919–1920s | Difusión regional; no se atribuye a una sola causa. |
| 006 · 1929 | Autonomía universitaria mexicana; reseña de la UNAM. |
| 008 · 1937 | Fundación de la UNE brasileña; historia institucional. |
| 013 · 1958 | Ley Orgánica de la Universidad de la República; IMPO. |

Siete hechos aprobados provisionalmente, siete interpretaciones retenidas, nueve fuentes en la capa (cinco nuevas y cuatro normalizadas), diez respaldos y una asociación contextual. Los localizadores y límites de consulta están en `content/memoria/editorial/revision_17_11.json`. No se consultaron todas las actas originales ni se verificó integralmente la totalidad de las fuentes académicas.

## Lectura complementaria solicitada por el propietario

`content/memoria/editorial/lectura_financiacion_ley30.json` contiene siete secciones originales, quince referencias con localizadores, cinco enlaces a hitos persistentes y dos datos de matrícula histórica. Distingue el presupuesto base de 1993 de una supuesta matrícula legal fija; el IPC del artículo 86, el PIB del artículo 87, los aportes adicionales y las reformas de 2015 y 2026. Expone actores institucionales, movilizaciones, propuestas y autoría legislativa sin atribuir posturas individuales no documentadas. Está fuera del catálogo canónico y del APK, pendiente de revisión humana y de incorporación a la biblioteca de lecturas en las fases posteriores; no incrementa el contador de microfases.

## Verificación

- `python -m unittest discover -s tools/memoria-build -p 'test_*.py'`: 80 pruebas aprobadas (7 nuevas).
- `python tools/memoria-build/revision_editorial.py --revision-17-11`: 50 hitos, 64 fuentes canónicas; no publicable.
- `python tools/memoria-build/verificar_catalogo_jvm.py --revision-17-11`: 50 alias resueltos y 179 incidencias de publicación esperadas (no incluye el suplemento de lectura).

35 de 50 hitos tienen decisión editorial. Pendientes: 15 hitos de América Latina, revisión de interpretaciones y de fuentes primarias, incorporación de lecturas y Gradle/Android. El cierre de M16 sigue diferido. Siguiente: 17.12.
