# 17.23 — Motor educativo determinista

Estado: desarrollo aislado, no acreditado en Android. No se habilita todavía la pantalla Retos.

## Diseño

- `MotorEducativoMemoria.kt` en `:core:domain/commonMain` no requiere Android, red, reloj, base de datos ni librerías de aleatoriedad.
- El banco versionado contiene preguntas explícitamente revisadas, con identificadores opacos para enunciados y alternativas. Cada pregunta vincula la revisión del catálogo, de la afirmación, de la fuente y de la evidencia, con un localizador exacto. Una modificación del catálogo exige revisar el banco; no se recicla una aprobación desactualizada.
- Se excluyen preguntas no aprobadas, duplicadas, sin respaldo o localizador, con opciones vacías/repetidas, sin distractores o sin alternativas válidas. Se permiten varias alternativas equivalentes, siempre que cada una sea revisada como válida. El motor no certifica la verdad ni la equivalencia semántica de las opciones: eso corresponde a la revisión editorial.
- La sesión recibe semilla explícita, revisión del banco y cantidad (1 a 30; 10 por defecto). Ordena preguntas y alternativas mediante FNV-1a sobre unidades UTF-16, con identificador como criterio de desempate. Misma versión del motor, semilla y contenido revisado producen el mismo orden independientemente del orden de entrada. No es un mecanismo criptográfico ni una distribución aleatoria garantizada.
- Las tarjetas no exponen respuestas correctas. `pista(id, indice)` devuelve la pista o `null`; `responder(id, opcion)` devuelve explicación, alternativas válidas y cita APA/localizador, afirmación, tipo y acontecimiento. IDs ajenos a la sesión devuelven `null`, no un error del estudiante.
- `repetir()` conserva el orden y no aplica penalización. El motor no mantiene puntuaciones, intentos, respuestas, tiempos ni perfiles. La sesión es una instantánea en memoria; si cambia el catálogo o se retira contenido, la futura UI debe descartar la sesión y reconstruirla.

## Integración y publicación

`BancoRetosMemoria.kt` proporciona `iniciarRetoMemoria(...)` como entrada para fases siguientes. El banco público permanece vacío porque el catálogo histórico no cuenta con autorización editorial. Las preguntas de prueba son sintéticas y solo existen en `tools/memoria-build`. No se incorpora el manuscrito retenido al APK. No se generan preguntas de hechos históricos automáticamente; antes de habilitar el banco, se requiere revisión humana de enunciado, respuesta(s), distractores, pistas y explicación, así como validación del catálogo vigente.

La microfase 17.24 implementará Huellas del tiempo, con reglas específicas de ordenación de fechas, empates y accesibilidad. No se afirma que esa UI esté implementada aquí.

## Reproducción de verificaciones

Desde la raíz, con Kotlin/JVM instalado:

```sh
kotlinc core/model/src/commonMain/kotlin/com/campusdigital/core/model/memoria/CatalogoMemoria.kt \
  core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/memoria/MotorEducativoMemoria.kt \
  feature/historia/src/main/kotlin/com/campusdigital/feature/historia/BancoRetosMemoria.kt \
  tools/memoria-build/TestMotorEducativoMemoria.kt -include-runtime -d /tmp/motor-memoria.jar
java -jar /tmp/motor-memoria.jar
python -m unittest discover -s tools/memoria-build -p 'test_motor_educativo.py'
python -m unittest discover -s tools/memoria-build -p 'test_*.py'
```

Resultados: 39 comprobaciones Kotlin aisladas, ocho pruebas estáticas nuevas; 185/194 en la suite acumulada. Las nueve incidencias de regresión corresponden a archivos base ausentes (ocho errores en progreso privado, una auditoría de integración). Gradle, pruebas Android, validación editorial y accesibilidad de futuros retos pendientes. Se conserva la acreditación 59/121.
