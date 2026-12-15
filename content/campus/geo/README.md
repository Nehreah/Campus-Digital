> Actualización: el extracto real de Meléndez y los assets vectoriales ya están incorporados. Consultar [Acumulado 03](../../../docs/campus/ACUMULADO_03.md) para flujo actual y rutas manuales. El flujo PMTiles histórico no es el formato activo.

# M13.4 — Grafo peatonal de Meléndez

El generador `tools/campus-map/grafo_senderos.py` convierte un extracto **OSM JSON** revisado (elementos `node` y `way`, con ID, coordenadas y referencias completas a nodos) a GeoJSON RFC 7946. No descarga datos, ni deduce conexiones por proximidad. Esta entrega no contiene el extracto real ni `senderos.geojson`.

## Producción y revisión

1. Obtener un extracto local, fechado y autorizado de OpenStreetMap, conservar la versión original y registrar su procedencia y licencia ODbL. Incluir nodos de las vías completas que cruzan la cobertura. Revisar el perímetro y los accesos públicos con documentación del campus. No usar las coordenadas sintéticas de las pruebas.
2. Usar los cuatro límites oeste, sur, este y norte del PMTiles validado; definir una cobertura coherente con el mapa. Ejecutar desde la raíz (sustituir los marcadores por valores reales):

   ```sh
   python3 tools/campus-map/grafo_senderos.py extracto.json \
     --bbox OESTE SUR ESTE NORTE \
     --fuente 'URL del extracto y fecha de consulta'
   ```

3. Revisar gráficamente los segmentos exportados. Para retirar un tramo cerrado, erróneo o no verificable, proporcionar un JSON con `--correcciones correcciones.json`. Formato: `{"excluir":[{"id":"osm:ID_VIA:INDICE","motivo":"motivo documentado","fuente":"referencia y fecha"}]}`. Los identificadores corresponden a la vía original y al índice de su segmento (base cero). Mantener la revisión vinculada al extracto, porque los índices cambian entre versiones. No se admiten adiciones arbitrarias: cualquier conexión nueva exige geometría y topología corregidas con evidencia en la fuente, nueva procedencia y revisión de licencia.
4. Resolver discontinuidades por revisión de la fuente, nunca mediante líneas rectas automáticas ni omitiendo silenciosamente componentes desconectados. El generador rechaza también un grafo dirigido que no permita recorrer todos sus nodos en ambos sentidos de alcanzabilidad. Puede ser necesario redefinir la cobertura o documentar y excluir componentes realmente ajenos al grafo. Si falla, el último archivo válido no se modifica.
5. Ejecutar `python3 -m unittest discover -s tools/campus-map -p 'test_grafo_senderos.py' -v`. Revisar cruces a distinto nivel, accesos restringidos, horarios, escaleras y barreras con datos reales. Mantener los avisos de información referencial y atribución OSM. No publicar como información de accesibilidad certificada.

## Contrato de salida para M13.5

`senderos.geojson` es una FeatureCollection WGS84, con bbox y miembro adicional `campus_graph` (versión 1, cantidades, conectividad, procedencia, licencia y SHA-256 de los archivos de entrada). Los nodos son Point con `clase=nodo`, `id` como cadena de ID OSM. Cada tramo es LineString entre dos nodos OSM, con `clase=tramo`, `desde`, `hasta`, `direccion` (`ambos`, `ida`, `vuelta`), `metros` (Haversine, redondeado a milímetros), `osm_way`, `tipo`, `superficie`, `silla_ruedas`, `escaleras`, `capa`, `puente` y `tunel`. Los extremos se conectan exclusivamente por identidad de nodo, no por coordenadas coincidentes. La dirección es relativa a la geometría del tramo. A* deberá respetar la dirección y usar una heurística compatible con el redondeo de distancias. No se incluyen entradas a edificios inferidas por cercanía.

Política conservadora inicial: caminos peatonales explícitos y tipos seleccionados de calzada con `foot` explícitamente permitido; se excluyen áreas, interiores, construcciones, vados, restricciones condicionales y barreras sin acceso peatonal confirmado. No es un motor exhaustivo de permisos OSM: no interpreta relaciones complejas, restricciones temporales ni accesibilidad integral. Revisar estos aspectos antes de habilitar rutas reales. El recorte solo retiene segmentos con ambos extremos dentro de la caja. El límite provisional de salida es 8 MiB; medir el archivo real. La salida se guarda en `content/campus/geo`, todavía no se empaqueta en el APK.

## Referencias

- [RFC 7946: GeoJSON](https://datatracker.ietf.org/doc/html/rfc7946)
- [OSM: Guidelines for pedestrian navigation](https://wiki.openstreetmap.org/wiki/Guidelines_for_pedestrian_navigation)
- [OpenStreetMap: licencia y atribución](https://www.openstreetmap.org/copyright)

## M13.5 — Motor de rutas en código común

`LectorGrafoPeatonal.leer(bytes)` devuelve `Resultado<GrafoPeatonal>`; comprueba el contrato v1, límite de archivo, cobertura, geometría, peso y conectividad. `GrafoPeatonal.calcular(origen, destino, cancelar)` recibe IDs de nodos OSM de entradas documentadas y devuelve `Encontrada` (nodos en orden, tramos con dirección efectiva y distancia en mm), `ExtremoDesconocido`, `SinRuta` o `Cancelada`. `procedencia` conserva fuente, licencia, atribución y hashes declarados; estos metadatos no sustituyen la validación de la fuente original. Los resultados son referenciales. La ruta más corta no equivale necesariamente a la más accesible.

A* utiliza pesos enteros y una heurística Haversine escalada por la mínima razón entre peso y distancia geodésica de los tramos; el pequeño margen numérico reduce el riesgo de sobreestimación por redondeo. No crea enlaces, ni almacena ubicación, ni solicita permisos. Ejecutar cálculo y lectura fuera del hilo UI y vincular la cancelación a la vida de la pantalla en M13.6. Antes de integrar, documentar la correspondencia de entradas de edificios con nodos; no unir por cercanía como si fueran senderos verificados.

Pruebas de regresión en `core/domain/src/commonTest/.../campus/`: siete del algoritmo (incluidos pares sintéticos, sentidos, cancelación y oráculo de mínimos) y cuatro del lector con datos sintéticos. Ejecutar `bash gradlew --offline :core:domain:jvmTest` con distribución y dependencias instaladas, y repetir con el grafo real validado. La verificación aislada no sustituye Gradle ni la comprobación de campo. M13.6 se encargará de selección de extremos, empaquetado del grafo real y representación cartográfica.

## M13.6 — Empaquetado y accesos revisados

Con el grafo real revisado y compatible con el PMTiles, copiar `senderos.geojson` a `app/src/main/assets/mapa-campus/`. Crear en esa misma carpeta `accesos.tsv`, UTF-8, separado exclusivamente por tabuladores. Primera línea: `grafo_sha256<TAB>HASH_SHA256_DEL_ARCHIVO_GEOJSON`. Segunda línea: `id<TAB>tipo<TAB>codigo<TAB>nombre<TAB>nodo<TAB>fuente`. Cada línea restante contiene un identificador único, tipo `entrada` (código vacío) o `edificio` (código exacto del catálogo), nombre legible, ID de nodo existente y referencia documental no vacía. Obtener el hash del archivo final con `sha256sum senderos.geojson`. Revisar cada acceso con plano y evidencia de campo; no asociar centroides o puntos por cercanía. Se permiten varios accesos para un edificio si se documentan por separado. No distribuir ejemplos sintéticos como datos reales. El archivo de accesos admite hasta 5000 filas y 2 MiB.

La app comprueba el hash, IDs, referencias al grafo y cobertura del mapa. La ruta se dibuja solo si todos sus nodos están en cobertura. Un origen manual puede ser una entrada o un acceso a edificio existente. La ubicación puntual fuera de cobertura sugiere una entrada por distancia geodésica; no crea una ruta exterior ni une la posición GPS al grafo. La selección de origen sigue siendo manual o confirmada por el usuario mediante el botón de cálculo. Si faltan archivos, el mapa/listado siguen utilizables. La ruta no certifica accesibilidad, seguridad ni horarios de apertura. La prueba de campo y la validación de licencias siguen siendo obligatorias.

### Acumulado 02
El formato actual de mapa base es campus.vector.json; la guía vigente está en docs/campus/ACUMULADO_02.md. La opción explícita --permitir-discontinuidades permite conservar componentes reales revisados y sentidos únicos, declarando conexo_dirigido=false; el lector recalcula y exige consistencia. Esta opción no permite generar atajos artificiales y solo se aplica después de revisar la fuente.
