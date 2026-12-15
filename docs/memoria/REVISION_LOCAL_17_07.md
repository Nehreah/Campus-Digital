# 17.07 — Revisión histórica de Cali y Univalle I

Consulta documental: 15 de diciembre de 2026. Se revisaron los cuatro primeros hitos locales (1945–1971) de los trece existentes; los nueve restantes corresponden a 17.08. Se preserva el atlas y el JSON de extracción íntegros. La capa `content/memoria/editorial/revision_17_07.json` contiene texto propio, notas, fuentes, localizadores y decisiones de revisión. `APROBADO` indica suficiencia documental provisional para la redacción acotada, no revisión profesional ni autorización de publicación. `RETENIDO` impide publicar la interpretación original. No se incluyen imágenes ni citas extensas.

| Hito | Hecho revisado | Discrepancia o límite |
|---|---|---|
| 009 | Creación por ordenanza de 1945 y cambio de nombre en 1954 | Las reseñas no coinciden plenamente en los primeros programas y sedes; no se incorporan esos detalles. |
| 012 | Participación estudiantil en 1957 | Atribución explícita a la historia institucional; no se generaliza a toda la comunidad ni se atribuye causalidad exclusiva. |
| 020 | Debates de autonomía y decisiones académicas | No se proyectan retrospectivamente al periodo 1968–1970 todas las exigencias específicas de 1971. |
| 022 | Represión de la protesta y memoria del episodio de 1971 | Se excluyen cifras, versiones individuales en disputa y detalles de violencia; se prioriza la memoria y la investigación histórica. |

## Referencias y alcance de la consulta

Los enlaces, referencias y localizadores están en la capa JSON. Se consultaron páginas de historia institucional de 2020 y 2025, la historia de la Facultad de Ciencias Sociales y Económicas, la nota institucional de junio de 2026 sobre memoria histórica, y las fichas editoriales de Sosa Londoño (2018, DOI 10.15446/frdcp.n13.69625) y Vélez Quintero (2024, DOI 10.25100/sye.v0i53.12961). Las fichas académicas se normalizaron bibliográficamente, no se acredita lectura completa de los artículos. La referencia UIS (Acevedo Tarazona y González Rey) apareció en búsqueda, pero su apertura directa falló; queda pendiente. No se consultó el original de las ordenanzas ni expedientes de archivo: las reseñas son fuentes retrospectivas. Las cuatro interpretaciones del atlas siguen retenidas hasta contar con referencias teóricas y justificación explícita.

## Integración reproducible

```sh
python tools/memoria-build/extraer_atlas.py --comprobar
python tools/memoria-build/revision_editorial.py
python -m unittest discover -s tools/memoria-build -p 'test_*.py'
python tools/memoria-build/verificar_catalogo_jvm.py --revision-17-07
```

La capa está vinculada por SHA-256 a la extracción exacta. El combinador preserva los IDs, alias y fechas originales; rechaza cambios de alcance, duplicados y aprobaciones sin evidencia revisada. Se conservan las asociaciones previas no revisadas como pendientes; el catálogo combinado no es un producto de publicación y no se copia al APK. Resultado: cuatro hitos y cuatro afirmaciones factuales aprobados provisionalmente, cuatro interpretaciones retenidas, siete fuentes normalizadas (dos nuevas) y siete asociaciones de respaldo localizadas. El catálogo combinado conserva 50 hitos y 50 alias, y contiene 47 fuentes. Las ocho pruebas nuevas y 36 anteriores pasaron, así como la validación Kotlin/JVM aislada. El validador devuelve 265 incidencias de publicación esperadas. No se acredita compilación Gradle/Android ni revisión humana.

Siguiente: 17.08, nueve hitos locales restantes. M16.3–16.5 siguen diferidas al cierre.
