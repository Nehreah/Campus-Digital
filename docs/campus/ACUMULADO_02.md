# Acumulado 02 — Motor cartográfico ligero, rutas y publicación

## Decisión técnica
El campus es una cobertura pequeña y fija. El nuevo renderizador utiliza Android View/Canvas, geometría vectorial local WGS84 cuantizada a microgrados y proyección métrica local. Se retiró la dependencia directa MapLibre del build y se adaptaron Campus e Historia. El catálogo de puntos recuperado sigue disponible si falta la cartografía. El APK no requiere teselas, estilos remotos, fuentes web ni Tippecanoe; no se duplica el mapa en archivos privados. Se conserva el lector PMTiles anterior únicamente como código y pruebas históricas (no es el formato que consume la UI).
La vista inicial encuadra toda la cobertura. El usuario puede desplazar/ampliar, elegir marcadores, iniciar/detener el seguimiento GPS voluntario en primer plano, volver a la vista completa, ver precisión aproximada y trazado A* si está disponible. No se inventan calles o conexiones, no se guarda ni envía posición y no se certifica accesibilidad. La nueva cobertura debe estar contrastada con el plano institucional.
Las figuras simples completamente interiores se conservan; líneas se recortan sin crear enlaces artificiales. Los polígonos que cruzan la caja se omiten para evitar unir geometrías desconectadas. Relaciones multipolígono no se convierten automáticamente: revisar y ampliar la fuente cuando sea necesario.

## Qué se necesita para crear el mapa real
No se logró obtener el extracto desde la sesión: acceso al endpoint de OpenStreetMap bloqueado por política del navegador y el entorno de ejecución.
Puede obtenerse de [Exportar OpenStreetMap](https://www.openstreetmap.org/export?bbox=-76.539%2C3.366%2C-76.526%2C3.383) o del API oficial bbox desde un entorno con acceso autorizado. Guardar el archivo como `extracto.osm` (XML) o `extracto.json` (Overpass JSON) y conservar URL/fecha de descarga. La caja provisional oeste/sur/este/norte es -76.539,3.366,-76.526,3.383. Contrastarla con la DIU antes de distribuir; el área rectangular no es el perímetro oficial. El código no descarga datos durante el uso de la app.

```bash
# Desde la raíz del repositorio, con un extracto descargado y revisado:
mkdir -p content/campus/geo/produccion
python3 tools/campus-map/generar_vector.py extracto.osm \
  --bbox -76.539 3.366 -76.526 3.383 \
  --fuente 'URL real y fecha real del extracto' \
  --osm-json content/campus/geo/produccion/osm_normalizado.json
```

Genera `app/src/main/assets/mapa-campus/campus.vector.json` y `campus.vector.sha256`. No incluir PMTiles antiguos junto con estos archivos. El mapa incluye atribución OSM/ODbL y hash del OSM normalizado. Se necesita verificar geometrías y cobertura antes de distribución.

```bash
python3 tools/campus-map/grafo_senderos.py content/campus/geo/produccion/osm_normalizado.json \
  --bbox -76.539 3.366 -76.526 3.383 \
  --fuente 'URL real y fecha real del extracto' \
  --salida content/campus/geo/produccion/senderos.geojson
python3 tools/campus-map/proponer_accesos.py \
  content/campus/geo/produccion/osm_normalizado.json \
  content/campus/geo/produccion/senderos.geojson \
  content/campus/precargado/campus/edificios.json \
  --salida content/campus/geo/produccion/candidatos_accesos.csv
```

Si el grafo falla por discontinuidades, revisar primero topología, restricciones y fuente. Tras confirmar que existen sectores desconectados reales, se admite `--permitir-discontinuidades`: se conserva cada sector, el lector verifica la declaración y A* devuelve SinRuta para pares no alcanzables. No se crea ningún enlace entre componentes. Los candidatos CSV no son accesos publicados ni suponen autorización para cruzar un punto. Solo se vincula un código candidato si coincide el nodo real de entrada con la geometría OSM cuyo ref es un código de catálogo. Revisar rutas, horarios, restricciones y entradas, y crear accesos.tsv conforme al documento geo/README.md. Copiar el grafo y TSV revisados a app/src/main/assets/mapa-campus/. Mapa y grafo deben proceder del mismo OSM normalizado. No utilizar datos de pruebas en assets públicos.

## Peso
Original debug universal: 93.014.042 bytes (88,70 MiB).
Retirar las cuatro libmaplibre.so elimina 50.340.368 bytes comprimidos (48,01 MiB) del artefacto original.
Estimación aritmética sin recompilar: universal ~40,70 MiB; ARM64 ~35,34 MiB. El formato vectorial añade su tamaño real y R8 puede quitar código y recursos; no son mediciones de la APK nueva. SQLCipher se mantiene.

MapLibre y transitivas quedaron fijados en los lockfiles históricos; no se los falsificó ni se desactivó el bloqueo. Regenerarlos mediante Gradle y revisar diff (incluidas transitivas eliminadas) antes de construir:
```bash
./gradlew :feature:campus:assembleDebug :feature:historia:assembleDebug :app:assembleFossDebug :app:assemblePlayDebug :app:assembleFossRelease :app:assemblePlayRelease --write-locks --no-daemon
./gradlew check --no-daemon
./gradlew :app:assembleFossRelease -PcampusAbi=arm64-v8a --no-daemon
python3 tools/campus-map/medir_apk.py app/build/outputs/apk/foss/release/app-foss-release-unsigned.apk --abi arm64-v8a --limite-mib 25
```

El release gate mantiene presupuesto 25 MiB, comprueba la presencia y digest del mapa, coincidencia de extracto mapa/grafo y hash grafo/accesos; rechaza MapLibre residual, formato PMTiles legado y Memoria pública sin hechos respaldados. El artefacto final requiere recompilación, revisión de firma y prueba en Android.

## Memoria
El catálogo efectivo revisado técnicamente contiene 48 candidatos aptos para revisión final, dos retenidos, seis conceptos y 18 vínculos conceptuales pendientes. Se amplió el exportador para incluir conceptos y vínculos exclusivamente cuando estén aprobados, vinculados a hechos autorizables y respaldados por fuentes aprobadas. El hash de cada candidato abarca también esos datos; una edición invalida el acta anterior.

Se preparó `content/memoria/editorial/lote_revision_publicacion.json`. Contiene cada candidatura con hash y contenido exacto, decisión PENDIENTE y acta vacía. Nunca es asset Android. No autoriza nada. Leer/revisar cada candidato, registrar el ID, hash exacto y referencia a acta humana real en autorizaciones_publicas.json, aumentar revisionContenido y ejecutar catalogo_publico.py. Los conceptos/vínculos pendientes requieren revisión en el proceso editorial canónico antes de poder convertirse en candidatos. No se inventan actas ni se publican borradores. Pruebas que obligaban a que el catálogo permaneciera vacío se actualizaron para contrastar con las autorizaciones reales; el release gate impide publicar una versión vacía.
 
## Validación y límites
- 18 pruebas Python de cartografía, grafo, extracción XML, recorte y candidatos de acceso: aprobadas.
- 23 controles de auditoría de release: aprobados.
- Suite de Memoria: 262 ejecutadas, 260 aprobadas; una falla reproducibilidad por Pillow 13.0.0 frente a 12.3.0 fijada y un error por CairoSVG ausente. No alterar el manifiesto para hacer pasar el test; instalar versiones fijadas.
- Catálogo público verificado: 0 acontecimientos autorizados; no se ha modificado el archivo de autorizaciones.
- No se descargó Gradle ni el SDK Android en este entorno. Kotlin y ejecución en dispositivo pendientes. Los lockfiles deben regenerarse. No existe nueva APK probada.
- El mapa real y rutas esperan extracto y revisión de accesos. Probar recorrido físico con GPS, modo avión y visibilidad de cámara. Confirmar adecuación del nuevo renderer, uso de memoria, zoom, rotación, pérdida de señal, pausa y accesibilidad.
- Este acumulado conserva los cambios anteriores; se excluye el viejo APK debug de 88,70 MiB (se conserva en el ZIP de origen).

