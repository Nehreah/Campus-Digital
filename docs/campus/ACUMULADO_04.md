# Acumulado 04 – Canvas y navegación

Se conserva Canvas como renderizador ligero elegido por el usuario. No se añade MapLibre ni otra biblioteca nativa. La cartografía OSM, perímetro, catálogo y grafo conservan las garantías del [acumulado 03](ACUMULADO_03.md).

## Mejoras
- El mapa empaqueta estilos por tipo de vía según highway de OSM: de las 513 geometrías de vías en la caja de trabajo, 341 son del estilo genérico vehicular, 166 sendero y 6 escaleras. Es estilo cartográfico, no clasificación de transitabilidad ni cantidad dentro del perímetro. No se añaden árboles ficticios: no hay nodos etiquetados natural=tree dentro del perímetro del extracto.
- Dibujo de líneas según estilo, descarte visual de geometrías fuera de cámara, rutas de colores resueltos una sola vez y zoom de doble toque anclado al gesto. El efecto sobre CPU y batería queda pendiente de medición.
- Controles de filtros y rutas plegables, mapa de mayor protagonismo por defecto. Pulsar Rutas permite seleccionar origen/destino. La atribución OSM permanece visible.
- GPS: activar centra la cámara; arrastrar o ampliar manualmente pausa el centrado, preserva el punto GPS y permite explorar. Recentrar GPS reanuda el centrado. Campus completo y Detener GPS detienen la lectura. No se persiste la posición.
- Cuando se recibe una posición válida con precisión estimada de hasta 25 m, se sugiere un nodo conectado de la red real situado a no más de 25 m en línea recta. El usuario debe confirmar el punto. No se traza ni se inventa un camino desde el GPS; no es navegación automática, ni certificación de acceso.
- `docs/campus/vista_melendez.png`: vista directa de datos cartográficos reales, generada por `python tools/campus-map/vista_previa.py` (requiere Pillow, solo en desarrollo); no es captura de Android. El PNG queda fuera de assets.

## Tamaño
Los cuatro recursos cartográficos suman 304.254 bytes sin comprimir, frente a 293.813 del acumulado 03. El grafo no cambia. El nuevo atributo de estilos cuesta 10.441 bytes sin comprimir, sin dependencia binaria. No se ha medido una nueva APK.

## Verificación
- 21 pruebas Python de cartografía (incluyendo tipo de sendero), 26 de auditoría/publicación; superadas.
- Añadida prueba Kotlin de sugerencia GPS y exclusión de nodos aislados, lecturas imprecisas y puntos lejanos; escrita pero no ejecutada.
- Intento real: `bash gradlew --offline :feature:campus:assembleDebug :feature:historia:assembleDebug :app:assembleFossDebug --no-daemon --write-locks`; falla antes de resolver o compilar porque la distribución Gradle 9.5.0 no está instalada y la red para descargarla no es accesible. SDK no detectado. No se regeneraron locks, ni se generó APK.
- En entorno Android con red y SDK, ejecutar los comandos de ACUMULADO_02.md para regenerar locks, compilar las variantes, ejecutar tests y medir. No eliminar locks manualmente. Comprobar arranque en modo avión, panorama inicial y GPS, arrastre con posición visible, recentrado, pérdida de señal, salida de la pantalla, selección de sendero, filtros, rutas en componentes separados, rotación y TalkBack.
- Memoria permanece con candidatos pendientes de autorización humana; no se fabricaron contenidos. No se altera el gate de release de 25 MiB.

