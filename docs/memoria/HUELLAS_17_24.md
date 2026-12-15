# 17.24 · Huellas del tiempo

Avance parcial, no acreditado. Retos abre el minijuego offline. La publicación histórica sigue bloqueada: el banco específico de fechas revisadas está vacío y no incluye datos de prueba.

## Contrato editorial y algoritmo

Cada entrada vincula una fecha aprobada explícitamente con la revisión del catálogo, acontecimiento, afirmación de tipo HECHO, fuente, evidencia RESPALDA y localizador. Se exige igualdad de fecha y revisiones; se descartan duplicados y datos retenidos. La revisión específica de fecha exige comprobación humana: la presencia de una evidencia no demuestra por sí sola que la fecha esté documentada.

El motor común escoge hasta cinco tarjetas (configurable entre dos y ocho) por hash estable con semilla, independientemente del orden del catálogo. Se excluyen fechas desconocidas, aproximadas e intervalos. Años y meses sin día son elegibles solo si sus cotas no se solapan con las de otras tarjetas; dos días exactos idénticos son intercambiables. El límite superior interno con día 31 es conservador, nunca se presenta como fecha. La selección voraz no garantiza un conjunto máximo; cuando no obtiene dos tarjetas, la sesión queda vacía. No se ocultan posibles fechas incrustadas en títulos: eso requiere revisión editorial de las tarjetas.

Se comprueba una permutación completa sin duplicados ni IDs ajenos. Las inversiones estrictas invalidan el orden; los empates exactos no. La explicación muestra la fecha publicada, afirmación, referencia APA y localizador, con acceso al detalle del acontecimiento. El orden de las explicaciones entre empates es estable por ID, no implica precedencia histórica.

## Interfaz

Tarjetas con orden visible, botones Subir/Bajar con título y objetivo mínimo de 48 dp; arrastre por pulsación prolongada en un control separado, un paso por gesto de 32 dp o más. No es arrastre libre con animación ni auto-scroll. Comprobar, repetir las mismas tarjetas y cambiar semilla están disponibles sin penalización. El estado se mantiene en memoria durante la composición; salir o recrear la pantalla reinicia el reto. No se registra progreso, identidad, respuestas, tiempos ni puntuaciones. Hay estados de carga, error y catálogo insuficiente. El banco general de 17.23 se conserva separado porque sus preguntas de selección no representan permutaciones.

## Verificación

- 38 comprobaciones Kotlin/JVM aisladas: selección, permutaciones, empates, movimiento, versiones, evidencia, exclusión de fechas y banco vacío.
- 6 comprobaciones Kotlin de rutas actualizadas.
- 8 contratos estáticos nuevos; suite Memoria 193/202, con 9 incidencias preexistentes de archivos base ausentes.
- Dos pruebas instrumentadas escritas (vacío y controles de orden/repetición), no compiladas ni ejecutadas.
- Pendientes: Gradle y compilación Compose, pruebas de gesto, teclado y TalkBack en dispositivo, revisión y carga editorial de fechas. El ZIP no es el repositorio original completo. La acreditación permanece en 59/121.
