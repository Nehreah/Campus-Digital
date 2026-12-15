# 17.31 — Juegos adicionales II

Estado: implementación parcial, sin acreditación ni autorización editorial.

## Contratos

- **Hecho o interpretación:** las cuatro etiquetas canónicas del catálogo (hecho, testimonio, interpretación, hipótesis) se obtienen del tipo aprobado de la afirmación, no de afinidad ideológica. El texto es la afirmación del catálogo. Se muestra su categoría, una definición pedagógica, explicación revisada, APA y localizador. Clasificar un testimonio o una hipótesis no certifica la veracidad de su contenido.
- **Rastreador de fuentes:** cada opción es una referencia APA aprobada, vinculada a la misma afirmación con evidencia revisada y localizador. Se acepta cualquiera de las opciones que respalde; se muestran todas las opciones y se explica su papel (respalda, contradice, contextualiza), autoría y síntesis propia revisada. Las síntesis no se generan automáticamente ni se presentan como citas literales. Los originales se abren exclusivamente mediante el validador HTTPS de Biblioteca y confirmación explícita. No se comprueba disponibilidad externa.
- **Anatomía del movimiento y del campus:** una escena documentada y conceptos aprobados permiten una reflexión sobre interpretaciones posibles. Se exige fuente vigente para cada concepto y revisión del vínculo específico a la afirmación. La interfaz muestra la lectura elegida, definiciones, fundamentos y fuentes de todas las opciones, sin calificar opiniones. Un vínculo no registrado no invalida una interpretación. El motor común conserva internamente el conjunto de asociaciones revisadas; por su contrato requiere al menos una opción no vinculada y una vinculada. No se simulan acciones violentas ni se solicitan posturas políticas personales. No hay texto libre almacenado.

## Integración

Tres bancos vacíos hasta revisión editorial. `MotorJuegosCriticosMemoria` valida fichas por modo y delega orden y evidencia primaria en el motor de 17.23. Retos conserva los seis modos anteriores y agrega tres. Sesiones de hasta cinco fichas, selección individual (Rastreador acepta cualquiera de las referencias válidas), pistas progresivas, Zorrito en poses estáticas, repetición sin penalización, navegación a detalle y estados vacío/carga/error. Offline salvo apertura voluntaria de una URL externa. Sin permisos nuevos, ranking, cronómetro, telemetría ni registro de respuestas. La sesión es temporal y se reinicia al recrear la pantalla.

## Verificación

- 57 comprobaciones Kotlin aisladas aprobadas con fixtures sintéticos (`tools/memoria-build/TestJuegosCriticosMemoria.kt`).
- Ocho contratos estáticos nuevos aprobados. Suite de Memoria 249/258; mismos ocho errores de progreso privado y un fallo de navegación que en 17.30 por ausencia del proyecto base.
- Dos pruebas Compose instrumentadas escritas (estado vacío y lectura conceptual sin calificación), no compiladas ni ejecutadas. Pendientes Gradle, TalkBack, pruebas de cada modo, accesibilidad de enlaces, retorno a detalle y autorización editorial. Los nueve modos tienen implementación parcial; no se certifica el cumplimiento integral de todos los criterios del diseño original (incluidas variantes fotográficas y de campus de fases anteriores). Acreditación 59/121.

Siguiente desarrollo: 17.32 — cierre de implementación de Memoria: regresión, modo avión, migraciones, respaldo, permisos y licencias; mantener acreditación pendiente hasta cerrar verificaciones globales 16.3–16.5.
