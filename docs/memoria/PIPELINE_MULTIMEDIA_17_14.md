# 17.14 — Pipeline multimedia de Memoria

Estado: implementación y verificación local parcial. El paquete es de revisión, no de distribución. No cambia los assets Android ni acredita derechos de terceros automáticamente.

## Inventario y derechos

El parser HTML no ejecuta scripts ni descarga medios. Detecta siete etiquetas `img`, agrupadas por hash del origen en tres recursos. El registro `content/memoria/multimedia/registro.json` mantiene créditos, texto alternativo, referencias a acontecimientos y motivo de retención.

| Recurso | Apariciones | Revisión |
|---|---:|---|
| Córdoba 1918 | 3 | Commons atribuye al Archivo General de la Nación, autor no identificado, dominio público argentino. La ficha pide justificar también dominio público en EE. UU.; falta comprobación de alcance de distribución y original local. |
| Delegación santafesina | 3 | Ficha exacta inaccesible el 15/12/2026; atribución del atlas pendiente de contraste. |
| Figura del manuscrito | 1 | No se extrae ni redistribuye sin autorización específica. |

Consulta de derechos del 15/12/2026: [ficha Córdoba, revisión 1009706474](https://commons.wikimedia.org/w/index.php?title=File:Reforma_Universitaria.jpg&oldid=1009706474). La ficha de la delegación se conserva en el registro. Ninguna foto se descargó. No se crean imágenes históricas sustitutas ni se utilizan recortes de mockups.

## Ejecución

Python 3.10+; entorno de verificación Pillow 12.3.0 y libwebp 1.6.0. Instalar Pillow en un entorno virtual de herramientas; no añade dependencias Android.

```sh
python -m pip install Pillow==12.3.0
python tools/memoria-build/multimedia.py --verificar --salida /tmp/memoria-revision.zip
python -m unittest discover -s tools/memoria-build -p 'test_*.py'
```

La salida debe quedar fuera del árbol del proyecto. No se genera automáticamente un catálogo público ni se copia contenido a `src/main`. La reproducibilidad binaria se comprueba con la misma versión del encoder y plataforma; el manifiesto registra ambas versiones de biblioteca (Pillow y libwebp). Para actualizar deliberadamente el manifiesto se debe revisar el diff de `python tools/memoria-build/multimedia.py` antes de sustituir `manifiesto_revision.json`.

## Importación editorial de fotografías

El registro inicial está limitado a los tres orígenes inventariados del atlas; incorporar nuevas fuentes visuales requerirá extender y revisar el inventario. No hay una interfaz de aprobación automática. Mantener `RETENIDO` hasta obtener el archivo original y evidencia verificable de derechos, autoría y alcance territorial. Para un recurso efectivamente autorizado, consignar ruta en `content/memoria/multimedia/originales/`, SHA-256 del original, licencia admitida, evidencia HTTPS, `derechos: VERIFICADOS`, aprobación humana y alcance internacional, fuentes del catálogo y acontecimientos válidos. Solo entonces establecer `APROBADO`. Los campos son declaraciones editoriales, no una comprobación jurídica autónoma por parte del programa. El archivo de revisión conserva `publicable: false` incluso en ese caso.

El procesamiento comprueba hashes, confinamiento de rutas, límites de bytes/píxeles, formatos JPEG/PNG/WebP estáticos, y duplicados por bytes y píxeles RGBA. Respeta orientación EXIF y relación de aspecto, no amplía, no recorta ni recolorea; elimina metadatos de la exportación. Las imágenes con perfil ICC se retienen hasta normalización sRGB documentada. Originales y variantes son distintos. Calidad WebP 88/82/76/70; se rechaza si no cabe en el presupuesto. No hay sustitución silenciosa por una imagen de menor calidad.

| Límite | Valor |
|---|---:|
| Original | 20 MiB y 32 millones de píxeles |
| Miniatura | lado mayor ≤480 px; 200 KiB |
| Lectura | lado mayor ≤1440 px; 600 KiB |
| Recursos totales | 8 000 000 bytes |
| Sprites | 1 000 000 bytes |

## Zorrito Cañero

Se validan los hashes de los originales SVG, WebP, VectorDrawable, frames y hojas existentes. El ZIP de revisión incluye solo 11 vectores y cuatro hojas PNG, con textos alternativos, licencia GPL-3.0-or-later declarada por los manifiestos previos, créditos, duración, celda, pivote y frame estable. No se duplican los frames sueltos en el paquete. Aprobación artística pendiente. No son evidencia histórica.

Resultado local: 77 544 bytes de recursos, 7 177 de sprites, 15 recursos y tres retenidos. Se verificó reproducibilidad del ZIP y 11 pruebas nuevas (120 acumuladas). La conversión positiva usa una imagen sintética temporal, no una foto histórica. El presupuesto incluye recursos del ZIP de revisión, no el tamaño real del AAB, fuentes futuras ni overhead de Android. Pendientes: originales históricos autorizados, validación humana, compilación Gradle y medición del AAB.
