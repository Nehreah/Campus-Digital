# Memoria — 17.02 · Sistema visual

## Alcance y referencia

El mockup móvil aprobado es la referencia (zorrito gris, marfil, violeta y verde). El mockup de escritorio con zorro anaranjado queda descartado. Esta fase prepara un sistema reutilizable en `:core:designsystem`, paquete `com.campusdigital.core.designsystem.memoria`. No cambia el tema global, el destino `historia`, el shell, los permisos ni las dependencias. La navegación real se integra en 17.17. No se reutilizan fotografías simuladas del mockup ni se incorporan ilustraciones históricas sin procedencia.

## Tokens y semántica

| Rol | Claro | Oscuro |
|---|---|---|
| Fondo | #F7F6F2 | #11111B |
| Superficie | #FFFDF9 | #1F1F27 |
| Texto | #1F1F27 | #F7F6F2 |
| Acción principal | #5840C6 | #C3B5FF |
| Territorio | #1F644C | #A4D5B9 |
| Colección | #D6AC72 | #D6AC72 |

`TokensMemoria.kt` contiene los pares completos, incluidos bordes y error. Verde hoja #83A94E reservado a ilustración/acento; no usar como texto sobre marfil. Violeta para acción/selección, verde para territorio, ámbar para colecciones, texto e icono de comprobación para selección. Los colores son de trabajo, no institucionales. `TemaMemoria` aplica Material 3 de manera anidada; sigue el modo efectivo del padre (o recibe `oscuro` explícito). No aplicar este tema alrededor de la navegación global.

## Tipografía

Interfaz 12–32 sp, lectura editorial 18 sp con interlínea de 28 sp. No reducir tamaño para encajar: permitir saltos de línea y scroll. El plan requiere Plus Jakarta Sans y Lora con su correspondiente licencia SIL OFL. No estaban en el proyecto ni en el entorno; la descarga de upstream falló por DNS. Por tanto se utiliza `FontFamily.SansSerif` y `FontFamily.Serif` del sistema, sin fuentes remotas ni dependencia nueva. No se declara instalada ninguna de las dos familias del plan. Antes de acreditar 17.02, obtener archivos de distribución originales y avisos OFL de cada familia, revisar glifos españoles y pesos, incluirlos en `res/font`, registrar versión, hash y licencia por archivo y cambiar la familia del tema; mantener fallback local. No copiar tipografías de los mockups ni distribuir fuentes del sistema.

## Componentes disponibles

- `EncabezadoMemoria`: título y subtítulo, título con semántica de encabezado.
- `AccionMemoria`: acción principal, estado habilitado y mínimo táctil 48 × 48 dp.
- `FiltroMemoria`: selección explícita, icono de comprobación y semántica de Material; mínimo 48 × 48 dp.
- `TarjetaMemoria`: superficie, contorno, contenido flexible, padding de 16 dp.
- `EtiquetaMemoria`: territorio, colección y selección; texto siempre visible.
- `AvisoMemoria`: estado textual, anuncio polite, progreso de carga y acción opcional si hay callback. Estados inicial, carga, datos, vacío, sin resultados, no disponible, error, offline y seleccionado.
- `TextoEditorialMemoria`: estilo editorial. `MuestraMemoria`: catálogo de desarrollo, sin datos históricos ni destino de navegación.

```kotlin
TemaMemoria {
    TarjetaMemoria {
        EncabezadoMemoria("Memoria", "Historia del movimiento estudiantil")
        EtiquetaMemoria("Cali", TipoEtiquetaMemoria.TERRITORIO)
    }
}
```

## Adaptación móvil para las fases siguientes

| Pantalla | Patrón previsto (aún no implementado) |
|---|---|
| Inicio | Cabecera editorial, ilustración original, acción principal, accesos; una columna a 320 dp, dos si el contenido cabe sin recorte. |
| Cronología | Lista vertical perezosa, filtros y años en filas desplazables, etiquetas con texto. |
| Detalle | Fotografía acreditada con alternativa textual, fecha, contexto, fuentes y conexiones. |
| Rutas | Tarjetas verticales, territorio visible, acceso por botón sin depender de gestos. |
| Retos | Progreso con valor textual, alternativa a arrastrar, opción de movimiento reducido. |
| Archivo | Cuadrícula adaptativa; una columna con texto ampliado si es necesario. |
| Pasaporte | Sellos con estado textual y progreso, sin distinguir por color solamente. |
| Biblioteca | Búsqueda y lista editorial, fuente, fecha y acceso local cuando exista. |

El shell real controla insets y Atrás en 17.17; no crear una barra global paralela. Las cuatro previews del catálogo usan 320 dp con escala 2, 360×800 y 393×852 dp. No fijan alturas de tarjeta. Validar además los estados, el foco, TalkBack, escalado y contraste de imágenes en un dispositivo; la presencia de previews no equivale a una captura ni prueba renderizada.

## Verificación de esta entrega

`python3 tools/memoria-build/test_tokens_memoria.py`: seis grupos aprobados (22 pares de texto y 8 de componentes, opacidad y contrato estático de medidas/estados). Mínimo de texto: 5,82:1 claro y 6,90:1 oscuro; mínimo de componentes: 3,52:1 claro y 5,68:1 oscuro. Se comprueban los valores opacos, no píxeles renderizados ni estados deshabilitados/mezclas de Material. `TokensMemoria.kt` compilado aisladamente con kotlinc. Tres pruebas Android escritas: aislamiento del tema, semántica de selección y acción de estado offline; no ejecutadas. Gradle 9.5.0 no se descarga por UnknownHostException. Pendientes compilación Compose, fuentes originales, pruebas visuales de las cuatro previews, contraste en dispositivo y accesibilidad. La fase queda parcial. Siguiente: 17.03, zorrito editorial gris; no adelantar integración del shell ni cerrar publicación.
