# 17.08 — Revisión histórica de Cali y Univalle II

Consulta: 15 de diciembre de 2026. La capa `content/memoria/editorial/revision_17_08.json` completa el alcance de revisión local (13 hitos entre 17.07 y 17.08). Los nueve hitos de esta fase conservan sus identificadores, fechas de extracción y territorio. Las aprobaciones son provisionales: no certifican una revisión histórica profesional ni autorizan publicación.

| Hito | Decisión factual | Alcance y límite |
|---|---|---|
| 025 (1980) | Retenido | Forero Medina (2026) atribuye el desmantelamiento a 1980; la reseña institucional lo vincula a esa etapa. Una ficha municipal indexada menciona funcionamiento hasta 1981. No se pudo abrir el PDF municipal. No se presupone que ambas fechas describan el mismo acto. |
| 026 (1986) | Aprobado | La reivindicación de recuperación de residencias está documentada en el resumen de Forero Medina; no se afirma reapertura ni logro específico. |
| 029 (1998–2000) | Aprobado | Crisis y recuperación según reseñas institucionales; no se da por finalizada en 2000. |
| 031 (2005–2007) | Aprobado | Se documenta memoria institucional de pérdidas estudiantiles, sin atribuir responsables ni circunstancias individuales. |
| 033 (2007–2011) | Aprobado | Periodización de Sosa Londoño; no se afirma continuidad homogénea. |
| 035 (2011) | Aprobado | Contexto MANE y vínculo local documentado por la cronología de Cruz Rodríguez; no se afirma unanimidad. |
| 042 (2018–2019) | Aprobado | Comunicado del Consejo Académico del 24 de enero de 2019; se distinguen garantías anunciadas de resultados. |
| 045 (2020) | Aprobado | Nota del 8 de abril de 2020 sobre cursos virtuales y ajustes de evaluación; no se presupone acceso universal. |
| 047 (2021) | Aprobado | Nota del 6 de agosto sobre análisis de la coyuntura caleña; las explicaciones son hipótesis atribuidas, no causalidad probada. |

## Fuentes y pendientes

- Forero Medina, J. R. (2026). Revista Historia de la Educación Colombiana, 37(37), 35–55. [Ficha editorial y resumen](https://doi.org/10.22267/rhec.263737.142), publicado el 30 de septiembre de 2026. No se revisó el texto completo.
- [Ficha patrimonial municipal BICN-08-383](https://idesc.cali.gov.co/download/bic_2014/BICN-08-383.pdf): fragmento indexado; apertura directa fallida. Retener fecha exacta hasta consultar ficha y documentos de cierre.
- [Reseña Univalle 1945–2025](https://www.univalle.edu.co/lo-que-pasa-en-la-u/universidad-del-valle-1945-2025/), [75 años](https://www.univalle.edu.co/lo-que-pasa-en-la-u/75-anos-de-la-universidad-del-valle) y [síntesis histórica](https://www.univalle.edu.co/resena-historica-75-aniversario/sintesis-de-una-historia-brillante): retrospectivas institucionales, no archivos primarios.
- Sosa Londoño (2018), [ficha y resumen](https://doi.org/10.15446/frdcp.n13.69625). Cruz Rodríguez (2012), [ficha editorial](https://revistas.unal.edu.co/index.php/cienciapol/article/view/41520) y tabla cronológica en [copia indexada](https://www.academia.edu/37119995/La_MANE_y_el_paro_nacional_universitario_de_2011_en_Colombia). No se acredita lectura completa de los artículos.
- [Comunicado de reinicio académico de 2019](https://www.univalle.edu.co/lo-que-pasa-en-la-u/comunicado-del-consejo-academico-sobre-el-reinicio-de-clases), [evaluación durante la contingencia en 2020](https://www.univalle.edu.co/lo-que-pasa-en-la-u/definida-evaluacion-de-cursos-durante-la-contingencia) y [análisis sobre Cali en 2021](https://www.univalle.edu.co/lo-que-pasa-en-la-u/pistas-para-entender-el-estallido-social-en-cali): textos institucionales consultados.

Cinco incidencias de fuentes quedan registradas en JSON. Se conserva la referencia duplicada de la reseña de 2025 sin contarla como fuente independiente; la ficha de Torres Benítez (2021) es de alcance nacional y no basta para el hecho local. El portal de reflexiones académicas de la Facultad fue abierto, pero sus aportes individuales no se revisaron. El documento ONU queda para revisión nacional. Las nueve interpretaciones originales se retienen hasta cotejar sus fundamentos teóricos. No se copian imágenes ni textos extensos.

## Integración y pruebas

```sh
python tools/memoria-build/extraer_atlas.py --comprobar
python tools/memoria-build/revision_editorial.py --revision-17-08
python -m unittest discover -s tools/memoria-build -p 'test_*.py'
python tools/memoria-build/verificar_catalogo_jvm.py --revision-17-08
```

La capa 17.08 se vincula al resultado canónico de 17.07 y al SHA-256 de su archivo de revisión. La serialización canónica para el hash es JSON UTF-8, claves ordenadas y separadores compactos. La extracción original sigue vinculada a 17.07 y no se modifica. El combinador mantiene la interfaz anterior y prohíbe reemplazar fuentes previamente aprobadas sin una revisión explícita posterior. Las fuentes compartidas ya aprobadas se reutilizan sin modificarlas. No se genera un catálogo de producción.

Resultado: ocho hechos nuevos aprobados provisionalmente, un hecho retenido, nueve interpretaciones retenidas; seis referencias registradas en la capa (tres nuevas, una de estas pendiente), diez evidencias aprobadas y tres pendientes. Catálogo combinado: 50 hitos, 50 fuentes, 50 alias; 12 de los 13 hechos locales aprobados y uno retenido. 54 pruebas Python (10 nuevas) y validador Kotlin/JVM aislado aprobados; 242 incidencias de publicación esperadas. No se acredita Gradle, revisión humana ni publicación. Siguiente: 17.09, revisión Colombia I; M16.3–16.5 al cierre.
