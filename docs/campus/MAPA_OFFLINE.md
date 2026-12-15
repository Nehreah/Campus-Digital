# M13.1 — Mapa base offline de Campus Meléndez

## Alcance y decisiones

La pestaña Mapa comparte la pantalla Campus con Listado. El mapa usa MapLibre Native Android y un archivo PMTiles v3 con MVT; la base de 13.1 no incluía ubicación, marcadores, agrupación ni rutas; 13.2 y 13.3 amplían esa base según los apartados siguientes. El estilo va embebido, no depende de servidores, glifos, sprites ni de teselas públicas OSM. Los colores son referenciales. La alternativa accesible sigue siendo el listado. El archivo se copia a almacenamiento privado identificado por SHA-256 antes de cargarlo por `pmtiles://file://`, evitando depender de lecturas parciales de assets Android. Si no hay paquete, no se crea un mapa ficticio.

Se conserva la versión MapLibre fijada en el catálogo (`2026.11.2-globe`, pre-release); su resolución y compatibilidad deben probarse. No se cambian versiones de otras librerías ni se fabrican lockfiles. Como se agregaron dependencias, hay que regenerar los bloqueos con Gradle antes de compilar normalmente.

## Preparar los datos (no incluidos en esta entrega)

1. Obtener un extracto fechado de OpenStreetMap de la sede Meléndez y su entorno inmediato; registrar URL, fecha y licencia ODbL. Recortar y revisar la geometría; no tomar teselas del servidor público OSM. Conservar los datos derivados y la atribución conforme a la licencia. El límite de 32 MiB es una restricción provisional del cargador, no un objetivo de tamaño del APK.
2. Exportar GeoJSON WGS84 en cuatro capas (polígonos de suelo/zonas verdes `campus_areas`, polígonos de agua `campus_agua`, polígonos de edificios `campus_edificios`, líneas de vías y senderos `campus_vias`). Edificios y vías deben existir; agua y áreas son opcionales. No resolver discrepancias del catálogo ni dibujar senderos imaginarios.
3. Generar MVT mediante Tippecanoe con entradas `-L campus_edificios:edificios.geojson -L campus_vias:vias.geojson` y, si existen, `-L campus_areas:areas.geojson -L campus_agua:agua.geojson`. Por ejemplo, `tippecanoe -o campus.mbtiles -Z 14 -z 18 -L campus_edificios:edificios.geojson -L campus_vias:vias.geojson`. Convertir con `pmtiles convert campus.mbtiles campus.pmtiles` y verificar con `pmtiles verify campus.pmtiles`. Estas herramientas externas no se ejecutaron aquí.
4. Desde la raíz: `python3 tools/campus-map/preparar.py campus.pmtiles --fuente 'URL del extracto OSM y fecha de consulta'`. Se validan cabecera, cobertura local, MVT, tamaño, capas y metadatos. Se crean `app/src/main/assets/mapa-campus/campus.pmtiles`, `campus.sha256` y `procedencia.json`. El validador estructural no reemplaza una revisión geográfica ni verifica todas las teselas.
5. Regenerar locks de los módulos afectados (incluida app y feature): `./gradlew :feature:campus:assembleDebug :app:assembleFossDebug :app:assemblePlayDebug --write-locks`. Revisar las diferencias; ejecutar luego las compilaciones y pruebas del proyecto sin `--write-locks`. No se acredita la fase si la resolución falla.

## Cierre de fase

- Compilar en Android y probar inicio, salir/regresar a mapa, segundo plano, rotación y destrucción sin fugas ni crash. Comprobar zoom, desplazamiento, restablecer vista y error de paquete ausente/corrupto. Abrir en modo avión con caché limpia y verificar geometrías reales y atribución.
- Comparar APK y tamaño de descarga por ABI antes y después de agregar MapLibre y PMTiles; incluir arm64-v8a y demás ABI publicados, y registrar tamaños de librerías, archivo de teselas y APK de la misma variante. Medir además el almacenamiento de la copia privada. Revisar R8 en release. Si el presupuesto se excede, reducir cobertura/zoom o separar el paquete, sin omitir atribución.
- Verificar TalkBack, listado alternativo y contraste. Los datos OSM son referenciales. No hay mapas reales ni medición APK en este ZIP porque las fuentes y Gradle no están disponibles.

## Fuentes técnicas consultadas

- [MapLibre Android: PMTiles](https://maplibre.org/maplibre-native/android/examples/data/PMTiles/)
- [Especificación PMTiles v3](https://github.com/protomaps/PMTiles/blob/main/spec/v3/spec.md)
- [Limitación reportada de lecturas parciales desde assets](https://github.com/maplibre/maplibre-native/issues/4360)
- [MapLibre: artefacto fijado](https://central.sonatype.com/artifact/org.maplibre.gl/android-sdk/2026.11.2-globe)
- [OpenStreetMap: copyright y atribución](https://www.openstreetmap.org/copyright)


## M13.2 — Marcadores y zonas

Los puntos se extraen del catálogo, no de centros de polígonos ni de coordenadas deducidas. Se omiten los códigos ambiguos, las coordenadas ausentes o fuera de cobertura y, inicialmente, proyectados/discrepantes. El icono de cada categoría usa una abreviatura legible; el filtro prioriza su categoría cuando hay varias. Se agrupan los puntos por celda de Web Mercator, con contadores de hasta 99+ y diálogo de acceso a las fichas. La agrupación por cuadrícula es aproximada; dos puntos próximos pueden estar en celdas distintas. El listado sigue siendo la alternativa accesible.

La capa opcional `campus_zonas` debe contener polígonos o multipolígonos WGS84 documentados, con atributo `zona` de tipo texto (A, B, C, D o E). Revisar geometrías, solapamientos, límites y derechos de redistribución antes de incluirla; si no existen fuentes autorizadas se omite. Añadir `-L campus_zonas:zonas.geojson` a Tippecanoe y `--fuente-zonas 'Referencia, fecha y licencia de la fuente'` a `preparar.py`. El empaquetador registra procedencia; no acredita por sí mismo la exactitud geométrica. No mezclar datos con licencias incompatibles con ODbL. Incorporar los créditos específicos exigidos por las fuentes autorizadas antes de publicar. No se incluye ningún polígono real en esta entrega.

Cierre: verificar iconos de todas las categorías, recuento, selección individual y de grupos, zoom y retorno a ficha, coordenadas coincidentes, filtros, rotación, apertura/cierre repetido del mapa, zonas opcionales, modo avión y accesibilidad. Validar sobre Android con teselas y catálogo reales. Referencia de API: [GeoJSON en MapLibre Native Android](https://maplibre.org/maplibre-native/android/examples/geojson-guide/).


## M13.3 — Ubicación puntual y privacidad

La ubicación se solicita solamente al pulsar «Centrar en mi ubicación». No es requisito para navegar. Android 12+ permite conceder precisión aproximada; se solicitan ambos permisos en una sola petición, sin `ACCESS_BACKGROUND_LOCATION`. El manifiesto de app elimina el límite heredado de SDK 30 del permiso fino de BLE; comprobar la fusión en ambas variantes y que BLE no solicite nuevos permisos en Android 12+. Los proveedores del sistema pueden depender de servicios externos de Android; el módulo no realiza peticiones propias de red ni transmite coordenadas.

La consulta se realiza en primer plano con LocationManager, por un máximo de 20 s. Se descartan lecturas inválidas o de más de 30 s y no se muestra un punto si la precisión estimada supera 150 m o queda fuera de los límites del PMTiles. El umbral de 150 m es provisional; la cobertura del paquete no equivale al perímetro institucional. El punto azul representa la última lectura, no seguimiento continuo. Cancelar, ocultar o abandonar la vista elimina el marcador temporal; no se almacena el historial ni se solicita acceso de fondo. No se incorporan rutas en esta fase.

Cierre manual obligatorio en Android 26–30 y 31+: comprobar inicio sin petición, denegación y denegación reiterada, permisos aproximado y preciso, permiso de una vez, revocación y cambio de precisión, proveedor deshabilitado, modo avión/GPS, ausencia de señal, lectura fuera de cobertura, cancelación, cambio de pestaña, rotación y segundo plano durante búsqueda. Verificar desaparición de marcador y solicitudes, ausencia de datos personales en logs y almacenamiento, y acceso al listado sin permiso. Verificar manifest merger y locks en ambas variantes antes de certificar. No se han ejecutado estas pruebas en dispositivo.

Referencias: [Permisos en ejecución](https://developer.android.com/develop/sensors-and-location/location/permissions/runtime), [LocationManager](https://developer.android.com/reference/android/location/LocationManager).

## M13.4 — Grafo peatonal

El contrato GeoJSON, la herramienta de generación local, las correcciones documentadas y las pruebas se describen en [content/campus/geo/README.md](../../content/campus/geo/README.md). Se conserva la topología OSM y se exige conectividad dirigida; no se crean enlaces por proximidad ni se incluye cartografía ficticia. Diez pruebas Python sintéticas pasaron. Falta obtener el extracto real, revisar las restricciones y certificar la conectividad de Meléndez. A* y su integración Android corresponden a M13.5 y posteriores.

## M13.6 — Cómo llegar

La ficha de un edificio y el resumen de sus marcadores pueden abrir el selector de destino. El mapa permite elegir origen y destino documentados, calcular o quitar el recorrido, visualizar la distancia de A* y distinguir rutas con escaleras. Los filtros del mapa no impiden escoger otros accesos existentes en el selector. Para archivos, contrato y validación véase [grafo y accesos](../../content/campus/geo/README.md#m136--empaquetado-y-accesos-revisados). El cálculo funciona localmente y no crea rutas externas ni tramos GPS ficticios. Sin los dos archivos reales, las rutas no se habilitan.

Validación pendiente: regenerar locks con Gradle y comprobar `:app:assembleFossDebug`, pruebas de unidad, navegación desde ficha y marcador, cancelación, modo avión, ajuste de cámara, TalkBack, distancias contrastadas con recorridos de campo y comportamiento fuera de cobertura. Los cinco casos aislados de `AccesosRutaCampusTest` no sustituyen estas pruebas.

## Continuación — vista campus completo y GPS continuo
La implementación anterior de ubicación puntual queda sustituida en la pantalla por seguimiento explícito de GPS en primer plano. Ver [continuación y validación pendiente](CONTINUACION_CAMPUS.md). No se han incorporado datos geográficos reales nuevos ni se acredita compilación.
