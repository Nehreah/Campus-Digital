# 17.09 — Revisión Colombia I

Consulta: 15 de diciembre de 2026. Alcance elegido: siete hitos anteriores a la Ley 30 (1992); los ocho restantes corresponden a 17.10. La extracción y las capas anteriores son inmutables. Las fechas y alias se conservan. Aprobado significa revisión documental provisional, no autorización de publicación.

| Hito | Decisión | Fuente y alcance |
|---|---|---|
| 003 · 1909–1929 | Aprobado provisional | Soto Arango et al. (2018), ficha y resumen: congresos de 1910 y 1924, no fecha inaugural exacta. |
| 007 · 1929 | Retenido | Señal Memoria distingue fallecimiento el 7 y exequias el 8; Uniandes indica el 8. Cotejar registro primario. |
| 010 · 1954 | Aprobado provisional | Señal Memoria y Cruz Rodríguez (2016): conmemoración y represión; sin cifras. Reseña Uniandes presenta discrepancia en el nombre del estudiante de 1954. |
| 011 · 1957 | Aprobado provisional | Cruz Rodríguez, sección 1.1: participación estudiantil, sin causalidad exclusiva. |
| 014 · 1963 | Aprobado provisional | Cruz Rodríguez, discusión de la FUN: se normaliza el nombre Federación Universitaria Nacional. |
| 021 · 1971 | Aprobado provisional | Hernández Arteaga (2007), resumen: reivindicaciones académicas y presupuestales; falta documento original del Programa Mínimo. |
| 027 · 1989–1991 | Aprobado provisional | Comisión de la Verdad y Uniandes (2020): diferenciar iniciativa informal y consulta oficial. |

Las siete interpretaciones originales se retienen hasta revisión teórica. La capa registra siete referencias (cinco incorporaciones y dos referencias originales normalizadas), ocho asociaciones aprobadas y dos pendientes. No se certifican fuentes primarias citadas indirectamente ni se copia material audiovisual o fotográfico. Los enlaces, localizadores y alcance de consulta constan en `content/memoria/editorial/revision_17_09.json`.

## Verificación

Desde la raíz: `python -m unittest discover -s tools/memoria-build -p 'test_*.py'` (63 pruebas, 9 nuevas). `python tools/memoria-build/revision_editorial.py --revision-17-09` (50 hitos y 55 fuentes). El validador Kotlin se ejecuta mediante `python tools/memoria-build/verificar_catalogo_jvm.py --revision-17-09`. Resultado JVM: 50 acontecimientos, 50 alias resueltos y 229 incidencias de publicación esperadas. El catálogo no es publicable. No se realiza compilación Android en esta fase. Pendiente revisión humana, documentos originales y texto íntegro de artículos consultados por resumen.
