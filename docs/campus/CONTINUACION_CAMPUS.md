> **Acumulado 02:** el motor PMTiles/MapLibre de este primer documento fue sustituido por el motor vectorial ligero. Ver [Acumulado 02](ACUMULADO_02.md) para instrucciones vigentes. El texto siguiente preserva el historial de la intervención inicial.

# Continuación del mapa y reducción del APK

## Estado y objetivo
La vista inicial debe mostrar toda la sede Meléndez, con cámara acotada al archivo cartográfico. El mapa y los accesos son locales. «Seguir mi ubicación» activa GPS preciso del sistema: actualiza marcador y cámara en cada lectura válida; el zoom elegido se conserva después del primer centrado. «Detener seguimiento» corta el GPS; «Ver campus completo» lo corta y restablece la vista. Al salir de la pantalla o pasar a segundo plano se elimina la ubicación y cancela el listener. No hay registros, red propia, permisos de fondo ni ubicación persistente. El tiempo de adquisición y precisión dependen del dispositivo.

### Cambios incorporados
- Catálogo de 131 edificios recuperado byte a byte del APK original (87 tenían coordenadas, no todas elegibles como puntos visibles). SHA-256 e integridad SQLite verificados. Se usa como respaldo de compilación cuando faltan las fuentes editoriales; no equivale a recuperarlas.
- Sin PMTiles se muestra un plano de puntos referenciales procedentes del catálogo, con GPS y aviso visible. No se dibujan calles ni polígonos ficticios. Las rutas quedan deshabilitadas.
- Si se entregan PMTiles verificadas, la cobertura y el estilo cartográfico existente prevalecen. Si hay senderos y accesos válidos asociados al grafo, se utiliza A* local y se representa el recorrido. Con GPS suficientemente preciso (≤50 m) se propone un acceso documentado dentro de 100 m; el usuario lo confirma, no se fabrica un enlace GPS al grafo.
- Exportador de capas OSM a GeoJSON y consulta Overpass reproducible, con validación de referencias de nodos y sin geometrías inventadas. No procesa multipolígonos de relaciones: revisar/convertirlos con una herramienta GIS cuando existan.
- Compilación individual opcional por ABI sin modificar la distribución universal predeterminada. La variante release ya tenía R8 y shrinkResources activos.

## Producción de datos reales (pendiente)
No se obtuvo un extracto OSM de esta sesión: la red de ejecución devolvió HTTP 406 para Overpass. La caja provisional abarca los extremos de coordenadas observados en el catálogo con margen (-76.539, 3.366, -76.526, 3.383), no certifica el perímetro. Contrastar con la Dirección de Infraestructura Universitaria:
https://diu.univalle.edu.co/la-universidad/mapa-del-campus
y revisar la cobertura completa.

En una máquina con conectividad, Python 3, curl, Tippecanoe y pmtiles CLI instalados:

```bash
mkdir -p content/campus/geo/produccion
curl --fail --show-error --silent --max-time 120 \
  --data-urlencode 'data@tools/campus-map/extracto_melendez.overpassql' \
  https://overpass-api.de/api/interpreter \
  -o content/campus/geo/produccion/extracto.json
python3 tools/campus-map/exportar_capas.py content/campus/geo/produccion/extracto.json \
  --bbox -76.539 3.366 -76.526 3.383 --salida content/campus/geo/produccion/capas
```

Inspeccionar edificios, vías, áreas y agua en un visor GIS. El conjunto extraído de OSM requiere atribución y cumplimiento de ODbL. Las vías visibles en el mapa no implican permiso peatonal. Las relaciones complejas, restricciones y accesos deben contrastarse. Conservar la fuente original fechada. No descargar teselas públicas masivamente.

En la raíz, una vez revisadas las geometrías, producir MVT y PMTiles (añadir capas opcionales con geometría real; omitir vacías):

```bash
tippecanoe -o content/campus/geo/produccion/campus.mbtiles -Z 14 -z 18 \
  -L campus_edificios:content/campus/geo/produccion/capas/campus_edificios.geojson \
  -L campus_vias:content/campus/geo/produccion/capas/campus_vias.geojson
pmtiles convert content/campus/geo/produccion/campus.mbtiles content/campus/geo/produccion/campus.pmtiles
pmtiles verify content/campus/geo/produccion/campus.pmtiles
python3 tools/campus-map/preparar.py content/campus/geo/produccion/campus.pmtiles \
  --fuente 'Overpass OSM, sustituir por URL y fecha reales de extracción'
```

Comprobar que los límites de salida cubren todos los puntos del campus. Usar los límites reales impresos por preparar.py para el grafo: no asumir que coinciden con la caja de extracción. Si una vía sale de la cobertura, recortar geometría correctamente con GIS y repetir.

Para rutas, seguir el contrato de content/campus/geo/README.md: generar `senderos.geojson` con grafo_senderos.py y revisar conectividad, accesos, escaleras y restricciones. Copiar grafo revisado y crear `accesos.tsv` con evidencia real y SHA-256 del grafo. No utilizar ejemplos ficticios ni inferir accesos por cercanía. La navegación A* está implementada, pero sigue bloqueada hasta disponer de ambos archivos. No certifica accesibilidad ni horarios; no es navegación giro a giro.

## Tamaño
La medición original está en MEDICION_APK_ORIGINAL.json. El APK de depuración ocupa 93.014.042 bytes (88,70 MiB), con unos 55,4 MiB de librerías nativas en cuatro arquitecturas. MapLibre es el principal coste; SQLCipher no debe retirarse para reducir tamaño. El APK de una sola ABI no contiene bibliotecas para las otras. No es necesario reducir las capas del mapa ni la resolución de datos históricos para lograr esta reducción.

```bash
# Dispositivos de prueba y compatibilidad: debug universal como antes.
./gradlew :app:assembleFossDebug
# Teléfono ARM64 (confirmar arquitectura, no asumirla).
adb shell getprop ro.product.cpu.abilist
./gradlew :app:assembleFossDebug -PcampusAbi=arm64-v8a
# Distribución reducida, R8 y shrinkResources ya activos.
./gradlew :app:assembleFossRelease -PcampusAbi=arm64-v8a
python3 tools/campus-map/medir_apk.py app/build/outputs/apk/foss/release/app-foss-release-unsigned.apk --abi arm64-v8a --limite-mib 25
```

El APK release de FOSS puede requerir firma antes de instalarlo. Publicar un artefacto separado por arquitectura con nombre inequívoco. No presentar el APK ARM64 como universal. El objetivo de 25 MiB sigue pendiente de medición real; el auditor universal anterior no se redefine ni se desactiva. El nuevo parámetro no elimina soporte de las demás arquitecturas.

## Validación
- 13/13 pruebas Python del exportador y grafo, incluidos datos sintéticos y rechazo de geometrías incompletas.
- La auditoría de publicación detectó un enlace al APK debug anterior; se retiró del sitio y se verificó nuevamente.
- SQLite integrity_check OK y hash coincide para la base recuperada.
- Compilación intentada: no pudo descargar Gradle 9.5.0 (Network is unreachable). No hay APK nuevo ni pruebas Kotlin/Android acreditadas.
- Pruebas de campo pendientes: apertura limpia en modo avión, encuadre completo, activar GPS, caminar, giro de dispositivo, cambio de permiso, pérdida de señal, salida de cobertura, detener seguimiento, salir de Campus, reabrir, seleccionar accesos reales y verificar rutas. Revisar accesibilidad, tamaño, permisos y consumo de batería.
- Memoria sigue pendiente de publicación editorial; este cambio no autoriza ni altera sus contenidos.

La versión fuente entregada no incluye el APK antiguo dentro de docs; permanece en el ZIP original. No confundirlo con una compilación nueva.
