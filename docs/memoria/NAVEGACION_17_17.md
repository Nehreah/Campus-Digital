# Memoria · navegación 17.17

## Contrato

Se mantienen las cinco pestañas, `Destino.HISTORIA`, la ruta pública interna `historia` y `:feature:historia`. El destino anterior se convierte en un grafo anidado del NavHost existente. La etiqueta visible cambia de Historia a Memoria. No se modifica el manifiesto ni se instala otro shell.

| Ruta | Pantalla | Estado |
|---|---|---|
| `historia/inicio` | Índice transitorio | Disponible |
| `historia/atlas` | Catálogo de acontecimientos | Consulta offline existente |
| `historia/cronologias` | Cronologías | En preparación |
| `historia/biblioteca` | Biblioteca | En preparación |
| `historia/lecturas` | Lecturas | En preparación |
| `historia/rutas` | Rutas temáticas | En preparación |
| `historia/retos` | Retos | En preparación |
| `historia/archivo` | Archivo | En preparación |
| `historia/pasaporte` | Progreso privado | Resumen y borrado confirmado existentes |

Las rutas son constantes sin parámetros de usuario. Se abre una sección solo desde el índice y se evita repetir aperturas por doble toque. El botón superior regresa al índice; el Atrás del sistema corresponde al controlador principal. Se conserva la selección de la pestaña mediante `NavDestination.hierarchy`; pulsar Memoria mientras está seleccionada no altera su pila. Las otras pestañas mantienen su comportamiento previo. `saveState`, `restoreState`, `launchSingleTop` y `rememberNavController` se mantienen para recuperar la navegación; `rememberSaveable` conserva la consulta del atlas.

Se separa la consulta offline de la vista de progreso, sin alterar la base cifrada. Las secciones pendientes no otorgan recompensas ni consultan contenido editorial. El catálogo público permanece vacío hasta que existan autorizaciones individuales; la ficha Ley 30, el marco y sus ampliaciones quedan intactos fuera del APK. La portada editorial se implementará en 17.18.

## Seguridad y límites

No se anuncian enlaces URI externos ni se añaden filtros BROWSABLE. Los accesos internos usan exclusivamente constantes. El analizador de rutas exactas rechaza desconocidas y parámetros, pero no constituye una auditoría del procesamiento de Intents de Android. Pendiente contrastar explícitamente Intents manipulados, restauración de versiones antiguas del grafo y muerte real del proceso; no se acredita el criterio de deep links del plan.

## Pruebas

- `python3 -m unittest discover -s tools/memoria-build -v`: 146 pruebas, ocho nuevas de contrato de navegación; las pruebas son estáticas o de lógica de herramientas, no de interacción Android.
- `kotlinc feature/historia/src/main/kotlin/com/campusdigital/feature/historia/SeccionMemoria.kt tools/memoria-build/TestNavegacionMemoria.kt -include-runtime -d /tmp/rutas-memoria.jar && java -jar /tmp/rutas-memoria.jar`: seis comprobaciones de la lista de rutas.
- `GrafoMemoriaTest`: tres pruebas instrumentadas escritas (jerarquía y regreso, cambio de pestaña, restauración de estado guardado). No se ejecutaron; la última emula guardado/restauración Compose, no una muerte real de proceso. Gradle requiere su distribución y SDK; pendiente validar la compilación y las pruebas en dispositivo.

No se marca la casilla 17.17 como acreditada. Continúa 17.18.
