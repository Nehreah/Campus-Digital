# 17.30 — Juegos adicionales I

Estado: implementación parcial; no autoriza contenido histórico ni acredita release.

## Mecánicas

- **Fragmentos:** reconstruir una afirmación factual del catálogo con un hueco y opciones revisadas. Prefijo + respuesta + sufijo debe coincidir exactamente con la afirmación aprobada. Se identifica como afirmación del catálogo, no como cita literal de una fuente. Los distractores, pistas y ausencia de ambigüedad semántica requieren revisión humana.
- **Adivina la época:** elegir una década de diez años con límites explícitos (p. ej. 1990–1999). Se excluyen fechas aproximadas, desconocidas, intervalos invertidos o que cruzan décadas. Las opciones son canónicas y la retroalimentación muestra la etiqueta de fecha documentada. La revisión editorial debe comprobar que la evidencia respalda la fecha.
- **Historias paralelas:** elegir un acontecimiento asociado por una relación dirigida, tipada y revisada. Debe existir un único destino válido entre las opciones; se rechazan alternativas con otra relación aprobada del mismo tipo, incluso en sentido inverso. Se exige evidencia vigente de ambos acontecimientos, y que las fuentes de la relación coincidan con las dos referencias. El fundamento y ambas citas se muestran después de responder; se puede consultar cada acontecimiento. La ausencia de una arista no implica ausencia de relación histórica. No se infiere causalidad.

## Integración

`FichaJuegoI` define los contratos por modo y `MotorJuegosAdicionalesMemoria` aplica validaciones específicas antes de delegar en `MotorEducativoMemoria`. Los tres bancos de producción están vacíos hasta revisión editorial. No se altera el catálogo público ni se añaden imágenes o datos históricos. Las sesiones son deterministas, con máximo predeterminado de cinco fichas y opciones ordenadas por semilla. Retos ofrece los tres modos nuevos con una interfaz común, Zorrito en poses existentes, pistas progresivas, explicación con APA y localizador, repetición sin penalización y estados de carga, error y vacío. Respuestas y progreso de sesión son temporales; se descartan al salir o recrear la pantalla. No hay telemetría, ranking, almacenamiento ni permisos nuevos.

## Verificación

- 52 comprobaciones Kotlin aisladas aprobadas con fixtures sintéticos; archivo `tools/memoria-build/TestJuegosAdicionalesMemoria.kt`.
- Ocho contratos estáticos nuevos aprobados. Suite de Memoria 241/250; mismos ocho errores de progreso privado y un fallo de integración de navegación que en 17.29, por archivos del proyecto base ausentes.
- Dos pruebas Compose instrumentadas escritas, no compiladas ni ejecutadas: estado vacío y fragmento con pista, respuesta y repetición. Pendientes pruebas de los otros modos en dispositivo, compilación Gradle, TalkBack, rotación, retorno a detalle y revisión editorial de cada banco. El ZIP es un overlay y no contiene el proyecto base completo. Acreditación sin cambios: 59/121.

Siguiente desarrollo: 17.31 — Juegos adicionales II (hecho o interpretación, rastreador de fuentes y anatomía del movimiento/campus).
