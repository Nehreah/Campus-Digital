# Acumulado 07 — Navegación peatonal vectorial local

## Cambios
- La cobertura y el grafo OSM incorporados siguen intactos. El mapa inicial continúa encuadrando Meléndez y el GPS se sigue habilitando por botón.
- Se añade estimación de recorrido restante, próximo giro geométrico en el sentido origen-destino y cercanía al punto de llegada. La posición azul sigue siendo la lectura GPS, nunca una ubicación sintetizada. Precisión insuficiente o proyección ambigua suspende las indicaciones.
- Tras tres lecturas sucesivas fuera de la ruta estimada se ofrece, si hay un nodo cercano y precisión suficiente, recalcular desde ese nodo mediante confirmación. No se traza una conexión artificial desde el GPS. Si no hay otro recorrido, se conserva el anterior. No hay seguimiento en segundo plano.
- Para edificios catalogados sin acceso aprobado puede sugerirse un nodo del sendero a no más de 35 m en línea recta. El usuario lo confirma; no significa que sea una entrada ni que exista conexión peatonal entre edificio y nodo.
- Opción de evitar las escaleras registradas. No implica accesibilidad certificada ni ausencia de obstáculos o escaleras sin cartografiar.
- Los nombres de los edificios aparecen al acercarse, sin solapar otros marcadores; se mantienen códigos y fichas. El panel de opciones de ruta es desplazable.
- Se mantienen la separación y persistencia local de noticias y horarios del acumulado 06.

## Auditoría reproducible del grafo
Ejecutar desde la raíz:
```bash
python tools/campus-map/auditar_rutas.py app/src/main/assets/mapa-campus/senderos.geojson
```
Resultados en COBERTURA_RUTAS_07.json. Hay 389 nodos, 386 tramos bidireccionales, 14 componentes y 56.152 pares ordenados alcanzables de 150.932 posibles (37,20 % de pares de nodos, no de edificios ni superficie). Al excluir los seis tramos con escaleras registradas, quedan 19 componentes y 30.548 pares alcanzables. La mayor componente pasa de 225 a 113 nodos. No se crean enlaces ficticios para mejorar esa cifra. Revisar las discontinuidades contra el extracto OSM y sobre terreno antes de conectar sectores.

## Verificación y límites
84 pruebas Python de integración, release, mapa y calidad aprobadas. Se realizó la auditoría reproducible sobre el GeoJSON real. Se añadieron cuatro pruebas Kotlin de progreso, giros, precisión, ambigüedad y evitación de escaleras; no se ejecutaron porque no se dispone de Gradle/SDK operativo. Se debe comprobar UI en pantallas pequeñas, seguimiento GPS, selección de punto aproximado, recálculo, ausencia de señal y rutas en modo avión. No se generó una APK ni se midió el nuevo tamaño. La cartografía no crece en este acumulado. Los accesos de edificios y discontinuidades siguen pendientes de revisión. Memoria sigue con catálogo público vacío a la espera de aprobación editorial. La explicación de publicación independiente de noticias/horarios se reserva hasta completar los puntos 1 a 6.
