# Memoria — 17.04 · Zorrito Cañero pixel art

Adaptación original del modelo editorial gris de 17.03: orejas triangulares, hocico crema, manchas del lomo, patas oscuras, cola de punta clara y pañuelo verde. Se eligió 48 × 48 px (alternativa prevista en el plan maestro) para conservar esos rasgos. No se redujo el SVG ni se recortó el mockup: los polígonos y píxeles se trazan directamente en una cuadrícula sin antialiasing. Paleta de 16 colores opacos más transparencia, sin logotipos. La aceptación artística queda pendiente. Licencia propuesta GPL-3.0-or-later, como en 17.03.

| Estado | ID | Frames | Duraciones ms | Repetición | Estático |
|---|---|---:|---|---|---:|
| Espera | idle | 4 | 200, 200, 180, 200 | Sí | 0 |
| Pista | search | 6 | 180, 180, 200, 180, 180, 240 | Sí | 0 |
| Hallazgo | found | 6 | 120, 120, 140, 160, 180, 250 | No | 5 |
| Reflexión | reflect | 4 | 300, 350, 180, 350 | Sí | 0 |

El ciclo de hallazgo dura 970 ms y permanece en el último frame. Espera y reflexión cambian respiración, cola y mirada; pista mueve la lupa sin destellos ni partículas. No se incluyen sprites de caminar porque el plan solo los solicita cuando un minijuego los necesite. El primer frame neutral se reutiliza deliberadamente entre espera y hallazgo; no hay duplicados dentro de un mismo ciclo.

## Contrato de recursos

- Caja lógica `[0,0,48,48]`, pivote fijo `(26,43)` en el espacio entre las patas, línea de apoyo y=43. Todas las celdas conservan al menos 2 píxeles transparentes de margen, sin recortes ni contaminación entre frames.
- Veinte PNG individuales, manifiesto de dimensiones, pivote, paleta, tiempos y SHA-256, y hoja de revisión en `content/memoria/fox/pixel/`. Son recursos de trabajo, no se empaquetan en el APK.
- Cuatro spritesheets horizontales en `feature/historia/src/main/res/drawable-nodpi/`: único formato de distribución Android para esta familia; sin duplicar los PNG individuales. Una fila, 4 o 6 celdas de 48 × 48.
- `ZorritoPixelCiclo.kt` define los tiempos y transiciones. `ZorritoPixel.kt` ofrece un Canvas reutilizable con recorte exacto por celda, escala física entera, centrado en píxeles enteros y `FilterQuality.None`. No dibuja cuando el espacio es inferior a 48 px físicos.
- El anfitrión proporciona `visible` (incluido segundo plano) y `movimientoReducido`; la vista cancela el ciclo al ocultarse o salir de composición. También observa el ajuste global de animaciones Android, y si no puede observarlo se mantiene estática. El hallazgo se reinicia únicamente con una nueva clave `repeticion` o una nueva entrada al estado; al ocultarlo y mostrarlo dentro de la misma composición conserva el frame. No sustituye textos informativos, no recompensa tragedias y no debe tapar contenido documental.
- La conexión a las pantallas y a la preferencia persistida de movimiento reducido se hará en sus microfases. No se altera la pantalla provisional de Historia ni el tema global.

## Reproducción y verificación

```sh
python3 tools/memoria-build/generar_zorrito_pixel.py
python3 tools/memoria-build/test_zorrito_pixel.py
kotlinc feature/historia/src/main/kotlin/com/campusdigital/feature/historia/ZorritoPixelCiclo.kt tools/memoria-build/TestZorritoPixelCiclo.kt -include-runtime -d /tmp/fox-pixel-test.jar
java -jar /tmp/fox-pixel-test.jar
```

La generación requiere Pillow (herramienta de diseño, sin dependencia del APK). Siete pruebas estáticas y cuatro recorridos Kotlin con seis casos de escala entera aprobados. Las 19 pruebas anteriores de Memoria también pasan. Gradle, AAPT2, Compose, cambios del ajuste del sistema en vivo y verificación de la pausa en segundo plano siguen pendientes. No se certifica la microfase ni se presupone aprobación artística. Siguiente: 17.05, esquema canónico.
