# Memoria — 17.03 · Zorrito Cañero editorial

## Referencia y modelo

Ilustración vectorial original elaborada para este proyecto a partir de la dirección artística del mockup móvil gris. No se recortó el mockup ni se reutilizaron imágenes documentales. El personaje no es una mascota oficial ni una identificación zoológica. No porta siglas ni marcas institucionales. El modelo mantiene cabeza de orejas triangulares, hocico largo crema, manchas grises de lomo, cola voluminosa con punta clara, patas oscuras y pañuelo verde. Los acentos pardos se limitan al interior de orejas y detalles de pelaje. La aprobación editorial de estos nuevos dibujos sigue pendiente.

La fuente editable es `tools/memoria-build/generar_zorrito.py`: las funciones de cabeza, cola, torso, pañuelo y extremidades comparten geometría y paleta. Los SVG individuales son editables; `content/memoria/fox/master/model_sheet.svg` presenta las once variantes y la silueta. La hoja de presentación sí tiene fondo; los recursos individuales no.

## Inventario y uso

| ID de pose | Uso previsto |
|---|---|
| neutral | Inicio y estado vacío |
| explorer | Rutas, invitación a explorar |
| reading | Biblioteca y lectura |
| thinking | Reflexión, interpretación de fuentes |
| magnifier | Ayuda y búsqueda de pistas |
| celebration | Hallazgo o cierre voluntario; celebración moderada |

Bustos: `neutral`, `curioso`, `concentrado`, `satisfecho`, `amable`. Son imágenes independientes, no recortes de una hoja. No se usan reacciones jocosas para acontecimientos dolorosos. Las ayudas serán opcionales y no obstruirán texto o fotografías. El personaje no solicita afiliaciones, opiniones políticas ni interacción con fauna real.

## Proporciones, archivos y exportación

- Cuerpo completo: viewport común 360 × 360; orejas desde y=24, pies hasta aproximadamente y=329; cabeza orientada hacia la derecha, cola a la izquierda. Los gestos y accesorios no cambian la geometría maestra de cabeza ni el pañuelo. La pose explorador se presenta de pie; las demás, sentadas.
- Bustos: viewport 244 × 264, origen maestro (104, 4). Incluye cuello, hombros y pañuelo, sin cola ni patas. No cambiar el contorno de las orejas para expresar emociones.
- Contornos redondeados, sombreado plano contenido y manchas compartidas. Paleta editable en `master/palette.json`. No incluir logos ni fondos en los assets individuales.
- SVG y WebP lossless transparentes en `content/memoria/fox/editorial/`. WebP de cuerpo 720 × 720 y busto 488 × 528. Hoja maestra y silueta SVG en `master/`.
- Solo los once VectorDrawable se encuentran en `feature/historia/src/main/res/drawable/` con prefijo `memoria_fox_editorial_`. El APK no necesita incluir los WebP duplicados ni las hojas de trabajo. Utilizar `painterResource(R.drawable.memoria_fox_editorial_neutral)`, ajustar con ContentScale.Fit y omitir descripción si la ilustración es puramente decorativa. En otros casos proporcionar descripción contextual; nunca usar el personaje como única señal de estado. Integración de pantalla en fases posteriores.
- La licencia propuesta para las ilustraciones nuevas y el generador coincide con GPL-3.0-or-later del repositorio; véase `LICENSE`. `master/manifest.json` registra licencia y SHA-256 por exportación. No se atribuye autorización institucional ni titularidad de terceros. Revisar la aceptación de licencia/autoría antes de publicación.

## Reproducción y validación

Desde la raíz, en un entorno Python con CairoSVG 2.8.2 y Pillow 12.3.0 (herramientas de diseño, no dependencias del APK):

```sh
python3 tools/memoria-build/generar_zorrito.py
python3 tools/memoria-build/test_zorrito.py
```

Siete grupos de pruebas ejecutados: catálogo, hashes/licencia declarada, alfa y márgenes, igualdad píxel a píxel WebP/SVG, paridad de paths y colores de VectorDrawable, presupuesto de archivos y silueta. Revisión visual de la hoja maestra rasterizada con CairoSVG. Estas pruebas no demuestran que AAPT2 o Compose rendericen idénticamente. Gradle/Android no verificados; no se acredita la fase hasta revisión artística y pruebas de dispositivo. No se incluye aún pixel art, navegación ni cambios del tema global. Siguiente 17.04.
