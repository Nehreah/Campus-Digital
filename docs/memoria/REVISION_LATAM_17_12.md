# 17.12 — Revisión América Latina II y auditoría de lecturas

Consulta: 15 de diciembre de 2026. Se conserva el atlas original, los identificadores y todas las capas anteriores. Aprobación provisional de hechos acotados; no autoriza publicación.

| Hito | Contraste |
|---|---|
| 015 · 1966 | Intervención universitaria argentina: recorrido histórico UBA. |
| 016 · 1967–1968 | Reforma chilena: Memoria Chilena. |
| 017 · 1968 | Movimiento mexicano: cronología UNAM y demandas democráticas. |
| 018 · 1968 | Brasil: historia institucional UNE. |
| 019 · 1968 | Uruguay: entrevista histórica Udelar y ficha Markarian. |
| 023 · 1973–1980s | Dictaduras del Cono Sur: contraste limitado a Chile y Uruguay, sin atribuirlo a todos los países. |
| 024 · 1979 | Reconstrucción UNE: historia UNE y Archivo Nacional brasileño. |
| 030 · 1999–2000 | Huelga UNAM: sinopsis del libro en repositorio universitario. |
| 032 · 2006 | Movimiento secundario chileno: balance Universidad de Chile. |
| 036 · 2011 | Movimiento chileno por educación: balance Universidad de Chile. |
| 037 · 2012 | #YoSoy132: resumen de Ortega Olivares, Veredas. |
| 038 · 2014 | Ayotzinapa: búsqueda, verdad y justicia, comunicado CIDH. |
| 039 · 2018 | Mayo feminista chileno: ficha de Pavez-Soto. |
| 044 · 2019 | Antecedentes del estallido social chileno: no se afirma causalidad única. |
| 049 · 2024 | Marcha federal argentina: convocatoria y balance UBA. |

La capa contiene 15 hechos acotados, 15 interpretaciones retenidas, 14 fuentes (10 nuevas y 4 normalizadas) y 21 asociaciones documentales de respaldo. Los localizadores y límites se registran en `content/memoria/editorial/revision_17_12.json`. Se consultaron reseñas institucionales, fichas y resúmenes; no se certifica la lectura completa de todos los trabajos ni de archivos primarios.

## Biblioteca

`auditoria_lecturas_17_12.json` mantiene las 14 fichas, sus enlaces originales y notas, una referencia APA provisional por ficha, un enlace preferente de contraste y el estado de identificación. Todos los textos continúan pendientes. Se identificaron registros editoriales alternativos de CONICET y RedCol, así como el sumario oficial de OSAL. La fecha 2011/2014 en la ficha de Javeriana sigue en disputa; el registro de Carli en CONICET acredita edición y páginas sin demostrar correspondencia con el manuscrito. No se verificaron todos los enlaces secundarios ni se completaron páginas desconocidas. Tres páginas editoriales no abrieron directamente; se registran como resultados indexados o enlaces de repositorio. La lectura sobre financiación de la Ley 30 se conserva sin modificaciones, fuera de las 14 fichas originales.

## Verificación

- `python -m unittest discover -s tools/memoria-build -p 'test_*.py'`: 89 pruebas aprobadas (9 nuevas).
- `python tools/memoria-build/revision_editorial.py --revision-17-12`: 50 hitos, 74 fuentes; no publicable.
- `python tools/memoria-build/verificar_catalogo_jvm.py --revision-17-12`: 50 alias resueltos; 137 incidencias de publicación esperadas.

Los 50 hitos tienen decisión editorial: 48 aprobados provisionalmente y dos retenidos por discrepancias previas. Las 50 interpretaciones siguen retenidas. Gradle/Android no se verificaron en esta fase. Siguiente: 17.13, marco del manuscrito y narrativa transversal. M16 restante permanece diferido.
