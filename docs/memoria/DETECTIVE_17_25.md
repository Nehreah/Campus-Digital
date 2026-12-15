# 17.25 · Detective de archivo

Avance parcial, no acreditado. Retos ofrece un selector para Huellas del tiempo y Detective de archivo. El banco público de expedientes está vacío hasta autorización editorial; las pruebas sintéticas quedan fuera de los recursos de producción.

## Motor y contrato editorial

Se reutiliza el motor determinista 17.23. Cada expediente requiere una pregunta aprobada y versionada con una sola respuesta correcta, que debe ser el ID del acontecimiento de una afirmación de tipo HECHO. Cada alternativa es un acontecimiento aprobado, de revisión coincidente, con título igual al del catálogo; el motor común verifica opciones únicas, pistas, referencias y evidencia RESPALDA con localizador. Se rechazan duplicados y revisiones obsoletas. Un editor debe comprobar que las pistas son inequívocas y no desvelan la respuesta: el programa no certifica esa propiedad semántica.

El medio opcional exige revisión coincidente, derechos autorizados o dominio público, descripción alternativa, pie, autor y licencia; debe pertenecer al evento correcto y a la fuente citada. Se añade su descripción como pista textual, sin exponer rutas locales ni cargar imágenes. La distribución de archivos visuales continúa bloqueada por la política multimedia previa; esta fase no incorpora fotografías nuevas ni lector de imágenes. La descripción también debe revisarse como pista. La selección y el orden de alternativas dependen de una semilla reproducible.

## Interfaz

Pistas progresivas, alternativas en lista con controles de al menos 48 dp, retroalimentación sin puntuación ni castigo, respuesta documentada, enlace al detalle histórico, repetición del expediente, reinicio y cambio de semilla. Cuatro poses contextuales del Zorrito pixel existente (espera, pista, hallazgo y reflexión), estáticas deliberadamente hasta validar visibilidad de pantalla y ciclo de vida. No hay persistencia de respuestas, tiempos, progreso ni identidad. Solo se restaura la selección del tipo de reto; regresar del detalle puede reiniciar la sesión. Los estados de carga, error y catálogo vacío no generan material ficticio.

## Validación

- 40 comprobaciones Kotlin/JVM aisladas aprobadas; ocho contratos estáticos nuevos aprobados.
- Suite Memoria 201/210: nueve incidencias de integración preexistentes por ausencia de archivos del proyecto base.
- Dos pruebas Android escritas, no compiladas ni ejecutadas. Pendientes Gradle, interacción táctil, teclado, TalkBack, animación con ciclo de vida y distribución multimedia. La dependencia de activity-compose sigue el alias ya empleado en Campus y Asuntos, pero no se pudo verificar con el catálogo Gradle ausente.
- Acreditación sin cambios: 59/121. Siguiente desarrollo 17.26, Conexiones vivas.
