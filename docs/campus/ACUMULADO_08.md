# Acumulado 08 — Memoria: prácticas jugables y estado editorial

## Acceso
Historia > Memoria presenta el botón Retos y prácticas en la portada, sin necesidad de bajar hasta Tu recorrido. Retos abre Práctica por defecto; Historia conserva los nueve motores originales y sus accesos. Cada modo histórico indica si tiene datos disponibles. No se confunde la existencia de una pantalla con la existencia de preguntas válidas.

## Prácticas
Se incorporan dos ejercicios originales por cada modo (18 en total): ordenación cronológica, deducción documental, relaciones conceptuales, completar afirmaciones metodológicas, décadas, relaciones temáticas/temporales, clasificación de afirmaciones, contraste de fuentes y exploración de perspectivas. Los ejercicios usan textos didácticos o escenarios identificados explícitamente como ficticios, sin presentarlos como historia de Univalle ni fuentes reales. Se encuentran en ModeloPracticaMemoria.kt, no en el catálogo editorial ni sus assets. Los controles son locales, admiten repetición y no exigen acertar para continuar después de leer la explicación. La práctica de anatomía invita a consultar todas las perspectivas, sin calificar opiniones.

El usuario puede registrar voluntariamente la finalización de un modo cuando ha pasado por los dos ejercicios. Se usa un sello estable practica_metodo_<modo>_v1 en la tabla de sellos existente de la base privada; no hay migraciones nuevas ni otra base. Se evita almacenar elecciones, intentos, calificaciones y reflexiones. El Pasaporte enumera las prácticas registradas por separado de los hallazgos históricos. El borrado existente también elimina esos sellos. Los respaldos existentes incluyen la tabla de sellos. No se guarda el ejercicio en curso entre cierres; solo una finalización que se haya confirmado. No se incorporó red ni permiso nuevo. No se certifica el cifrado/migración en Android sin pruebas reales.

## Estado histórico real
El catálogo público sigue vacío (0 autorizaciones); no se publica material pendiente. El lote editorial contiene 48 candidatos: 12 Cali/Univalle, 14 Colombia y 22 América Latina. Hay 2 excluidos, 6 conceptos pendientes y 18 vínculos pendientes. Los motores de Conexiones derivan sus rondas de conceptos y vínculos aprobados; los otros ocho modos necesitan bancos específicos revisados. Autorizar acontecimientos por sí solo no llena esos bancos. Tampoco se altera la validación de revisiones, fuentes, fechas y evidencias.

Inventario editorial reproducible:
```bash
python tools/memoria-build/auditar_retos.py
python tools/memoria-build/catalogo_publico.py --verificar
```
El resultado de inventario se conserva en content/memoria/editorial/inventario_retos_08.json (fuera del APK). El responsable editorial debe validar las actas y huellas de los candidatos, generar el catálogo mediante catalogo_publico.py y revisar las preguntas y sus referencias exactas conforme a los contratos de cada Banco*Memoria.kt. No se inventan actas ni se cambia el estado APROBADO provisional para convertirlo en publicación. La fecha de cada banco debe estar ligada a la revisión de contenido correspondiente.

## Comprobaciones
- 84 pruebas Python de integración, publicación, mapa y calidad aprobadas.
- Suite Memoria: 266 pruebas descubiertas, 264 aprobadas, 1 fallo y 1 error preexistentes en el entorno. Falta CairoSVG; Pillow 13.0.0 no coincide con 12.3.0 fijado en el manifiesto multimedia. Se mantiene el manifiesto y no se alteran las pruebas para ocultar esos problemas.
- Cuatro comprobaciones nuevas de separación, registro voluntario, reapertura/borrado SQLite e integración aprobaron dentro de la suite de Memoria. Son estáticas y SQLite, no ejecución Android.
- Se añadió un ejecutor JVM de los 18 ejercicios y una prueba instrumentada que abre las nueve prácticas; se actualizó el humo de los nueve modos históricos para seleccionar Historia. No ejecutados por falta de compilador Kotlin/Gradle/SDK operativo.
- El verificador de catálogo público confirma los 0 acontecimientos y revisión 1. No hay APK nueva.
- El documento histórico CIERRE_17_32.md conserva el estado de su entrega original. Este acumulado no certifica release. Se mantienen los cambios de mapa, horarios y noticias del 07 y anteriores.
