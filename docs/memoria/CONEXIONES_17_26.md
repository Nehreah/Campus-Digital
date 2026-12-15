# 17.26 · Conexiones vivas

Avance parcial no acreditado. Retos incorpora un ejercicio de selección de acontecimientos vinculados a conceptos del catálogo público local. No se añaden contenidos históricos ni se modifica la política editorial.

## Contrato

El motor excluye identificadores duplicados, revisiones no aprobadas, fuentes sin referencia, afirmaciones sin texto, vínculos cruzados o sin explicación y evidencia sin localizador o que no respalda la afirmación. El concepto también necesita su propia fuente aprobada. No transforma testimonios, interpretaciones o hipótesis en hechos. La aprobación editorial se toma del catálogo validado en el repositorio; el motor no certifica por sí solo la verdad histórica de una relación.

Cada ronda ofrece hasta cinco acontecimientos con conexiones documentadas y hasta tres otros acontecimientos públicos; todas las alternativas documentadas ofrecidas se aceptan. Las opciones no documentadas no son necesariamente falsas; su ausencia de respaldo en el catálogo no demuestra inexistencia de una relación. No se exige una correspondencia uno a uno. La semilla determina el orden y el subconjunto sin depender del orden de entrada. La retroalimentación muestra cada vínculo válido de la ronda, su explicación, tipo de afirmación, referencia APA y localizador; el usuario puede consultar el detalle histórico. La limitación por ronda no excluye otras conexiones del catálogo en sesiones distintas. No se generan relaciones por similitud ni se infiere causalidad.

## Interfaz y privacidad

Lista predeterminada de botones de al menos 48 dp y vista opcional de tarjetas en dos columnas; ambas usan el mismo motor. Selección por toque, sin arrastre ni trazado de aristas. Repetición de una ronda, reinicio y nueva semilla. Estados de carga, error y ausencia de conexiones suficientes. Sin puntuaciones, penalizaciones, telemetría o persistencia de respuestas. El catálogo público actual no contiene conexiones aprobadas, por lo que la producción muestra el estado vacío; los datos sintéticos están únicamente en pruebas.

## Validación

- 39 comprobaciones Kotlin/JVM aisladas aprobadas; ocho contratos estáticos nuevos aprobados.
- Suite Memoria: 209/218. Las nueve incidencias (una falla y ocho errores) coinciden con las de 17.25 por archivos de integración y persistencia del proyecto base ausentes.
- Dos pruebas Android escritas; no compiladas ni ejecutadas. Pendientes Gradle, interacción, renderizado, tamaños de texto, TalkBack, autorización editorial. No hay prueba de un catálogo histórico real aprobado.
- Acreditación 59/121 sin cambios. Siguiente desarrollo: 17.27, Archivo vivo y pasaporte.
