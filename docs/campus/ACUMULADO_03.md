# Acumulado 03 — Cartografía real de Meléndez instalada

## Estado y alcance
Se incorporó el extracto aportado por el usuario el 15 de diciembre de 2026 (fecha exacta de extracción no declarada). SHA-256 de map.osm: ea577f4d745629e073cfbbe7c4405024c75f6f918c057be9df28f74a917495dc. Fuente: OpenStreetMap, relación 6119670, Universidad del Valle – Sede Meléndez. El extracto contiene los 23 miembros exteriores de esta relación; se reconstruyó el anillo cerrado con los identificadores OSM originales. Es un perímetro cartográfico, no una delimitación catastral certificada. El modo de mapa no requiere internet ni descarga de recursos durante el uso.

La caja de trabajo (-76.538, 3.36781, -76.5285, 3.38024) está dentro del extracto. El mapa se recorta visualmente al perímetro de la sede. Se cargan 648 geometrías en la caja (513 de vías, 106 de edificios, 27 de áreas, 2 de agua), no todas dentro del campus. 84 de las 87 coordenadas catalogadas quedan dentro del perímetro; las demás siguen disponibles en el listado. La visualización de edificios proyectados permanece desactivada por defecto. Las relaciones multipolígono distintas del perímetro no se convierten automáticamente.

## Uso
- En Campus > Mapa, la aplicación encuadra el campus completo; se puede ampliar y desplazar manualmente.
- Seguir mi ubicación activa el GPS preciso voluntariamente, muestra el punto azul y su radio de precisión y centra la cámara con lecturas válidas. Ver campus completo detiene el seguimiento y restablece la vista. Si no hay permiso/señal, el mapa sigue disponible. La ubicación no se guarda ni se transmite; se detiene el seguimiento al salir de la pantalla.
- Origen y Destino activan la selección sobre los puntos verdes de la red peatonal. Ampliar para escoger el punto adecuado, y pulsar Cómo llegar para calcular el recorrido. La ruta manual funciona sin conexión a un servidor.
- En una ficha de edificio, Cómo llegar permite marcar un punto del sendero cercano sin asumir que el edificio tiene una entrada verificada.
- El grafo tiene 389 nodos, 386 tramos y aproximadamente 11 km de geometrías peatonales. Hay 14 componentes débilmente conectados entre sí solo en su interior; no se simulan enlaces entre sectores. Si no existe camino, se indica expresamente. Se filtran restricciones conocidas, pero OSM no certifica accesibilidad, horarios ni apertura de accesos. No es navegación giro a giro ni recalcula automáticamente desde el GPS.
- Hay siete candidatos de acceso en el CSV editorial, ninguno aprobado ni vinculado de modo inequívoco con un código de edificio. No se distribuye accesos.tsv. El manifiesto activa la selección manual, con verificación SHA-256 del grafo. Para añadir accesos nominados: revisar físicamente, seguir geo/README.md, asociar nodo y código válidos, generar TSV y declarar accesos_revisados=true en el manifiesto de rutas. No basta con elegir el punto más cercano.

## Datos empaquetados
| Archivo | Bytes |
| --- | ---: |
| campus.vector.json | 84.900 |
| campus.vector.sha256 | 65 |
| senderos.geojson | 208.700 |
| rutas.manifiesto.json | 148 |
| Total sin comprimir | 293.813 |

La compresión ZIP de estos cuatro archivos da 37.449 bytes incluyendo cabeceras (aproximación, no tamaño real de APK). El mapa no añade una biblioteca nativa de renderizado. Se conserva la fuente OSM normalizada en content/campus/geo/produccion/osm_normalizado.json, fuera de assets y del APK. Datos cartográficos: © OpenStreetMap contributors, ODbL 1.0; https://www.openstreetmap.org/copyright. La fuente normalizada permite consultar y regenerar el grafo; el map.osm original permite regenerar también la huella de procedencia original.

## Regeneración
Desde la raíz, con el XML original guardado como map.osm:
```bash
python3 tools/campus-map/generar_vector.py map.osm --bbox -76.538 3.36781 -76.5285 3.38024 --fuente 'Extracto OSM XML aportado 2026-12-15; https://www.openstreetmap.org/relation/6119670; fecha exacta de extracción no declarada' --relacion-campus 6119670 --osm-json content/campus/geo/produccion/osm_normalizado.json
python3 tools/campus-map/grafo_senderos.py content/campus/geo/produccion/osm_normalizado.json --bbox -76.538 3.36781 -76.5285 3.38024 --fuente 'Extracto OSM XML aportado 2026-12-15; relación OSM 6119670; fecha exacta de extracción no declarada' --relacion-campus 6119670 --permitir-discontinuidades --salida app/src/main/assets/mapa-campus/senderos.geojson
python3 tools/campus-map/proponer_accesos.py content/campus/geo/produccion/osm_normalizado.json app/src/main/assets/mapa-campus/senderos.geojson content/campus/precargado/campus/edificios.json --salida content/campus/geo/produccion/candidatos_accesos.csv
python3 - <<'PY'
import hashlib, json
from pathlib import Path
p=Path('app/src/main/assets/mapa-campus')
m=dict(version=1,modo='seleccion_manual',grafo_sha256=hashlib.sha256((p/'senderos.geojson').read_bytes()).hexdigest(),accesos_revisados=False)
(p/'rutas.manifiesto.json').write_text(json.dumps(m,separators=(',',':'))+'\n')
PY
```
Revisar las discontinuidades antes de usar la excepción del generador con futuros extractos.

## Verificación y pendientes
21 pruebas Python de cartografía y 26 de auditoría/publicación aprobadas. Se verifica el perímetro reconstruido, la procedencia y hashes de assets, la geometría de los extremos y la permanencia de todos los tramos dentro del perímetro. No se compiló Android ni se probó GPS en dispositivo. El APK original era de 88,70 MiB; la eliminación de MapLibre y optimización anterior sigue vigente, pero solo la recompilación permite medir la APK nueva. Regenerar los lockfiles Gradle como se indicó en ACUMULADO_02.md, ejecutar check, compilar y medir el APK, probar arranque en modo avión, zoom y seguimiento real, pausa/reanudación y selección de rutas. Presupuesto release 25 MiB, todavía no acreditado.

Memoria conserva el lote de 48 candidatos pendientes de autorización humana, sin publicación de contenidos no aprobados. La puerta de release no admite un catálogo público vacío. Los archivos de acumulados anteriores conservan su contexto histórico y el estado anterior a la llegada del extracto.
