# 17.10 — Revisión Colombia II

Consulta: 15 de diciembre de 2026. Alcance: ocho hitos nacionales restantes, desde 1992 hasta 2026. Se conservan el atlas, la extracción, los identificadores, fechas, alias y capas previas. La aprobación es provisional y limitada al hecho redactado, no autorización de publicación.

| Hito | Decisión y alcance |
|---|---|
| 028 · 1992 | Ley 30: organización del servicio público y financiación. Jurinfo es un texto consolidado; distinguir redacción histórica y modificaciones posteriores. |
| 034 · 2011 | MANE: oposición coordinada a la reforma. Cruz Rodríguez (2012), ficha y resumen. Se retiene la afirmación específica del retiro legislativo hasta consultar directamente el acta correspondiente. |
| 040 · 2018 | Participación plural de organizaciones estudiantiles y sindicatos. Comunicado de la CUT y relato del Ministerio. |
| 041 · 2018 | Anuncio ministerial del 14 de diciembre: más de 4,5 billones de pesos. CUT reporta 5,85 billones incluyendo investigación; no se asumen montos equivalentes ni desembolsos efectuados. |
| 043 · 2019 | Convocatoria y movilización multisectorial del 21N, según Cider; Aguilar-Forero (2020), resumen, contextualiza la participación juvenil. |
| 046 · 2021 | Inicio el 28 de abril y hallazgos generales de la CIDH. Se acota a los antecedentes publicados por su mecanismo de seguimiento, sin cifras ni detalles de violencia. |
| 048 · 2023 | Ley 2307, artículos 1–2: financiación de gratuidad en matrícula de pregrado pública, no ejecución universal ni cobertura completa de sostenimiento. |
| 050 · 2026 | Ley 2568, artículos 1–4 y 8: modificación parcial del marco de financiación y fecha de expedición. No se evalúa la implementación ni se atribuye causalidad a un movimiento específico. |

Nueve fuentes registradas en la capa (cinco normalizadas, cuatro nuevas); diez respaldos y dos asociaciones contextuales. Se reutiliza la fuente c7 aprobada en 17.08 sin modificarla. Ocho interpretaciones retenidas. Los enlaces, localizadores y notas de acceso se encuentran en `content/memoria/editorial/revision_17_10.json`. Los enlaces originales no consultados integralmente siguen pendientes en la extracción; los textos normativos alternativos se identifican explícitamente. No se abrió el acta firmada de 2018 ni se revisaron presupuestos ejecutados, reglamentación de 2026, documentos primarios del retiro en 2011 o el texto completo de los artículos académicos. El catálogo sigue fuera del APK. Las fechas históricas parciales permanecen sin cambios.

## Verificación

Desde la raíz: `python -m unittest discover -s tools/memoria-build -p 'test_*.py'` (73 pruebas aprobadas, diez nuevas); `python tools/memoria-build/revision_editorial.py --revision-17-10` (50 hitos, 59 fuentes); `python tools/memoria-build/verificar_catalogo_jvm.py --revision-17-10` (50 alias resueltos, 202 incidencias de publicación esperadas). Los quince hitos nacionales tienen decisión editorial: catorce hechos aprobados provisionalmente y uno retenido de 17.09. No se realizó compilación Android; pendiente revisión humana, fuentes primarias y cierre editorial. Siguiente: 17.11, América Latina I.
