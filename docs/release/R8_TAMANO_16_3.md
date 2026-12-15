# 16.3 — Auditoría de R8 y tamaño

Estado: intervención parcial. No hay APK ni `app/build.gradle.kts`, wrapper o catálogo de versiones completos en el ZIP de modificaciones. No se puede acreditar el tamaño, R8 o el funcionamiento Android. El límite del APK universal FOSS release es **26 214 400 bytes (25 MiB)**, no el tamaño del ZIP de fuentes ni el tamaño instalado.

## Ejecución sobre el repositorio integrado

1. Revisar configuración de la variante `fossRelease`: minificación y shrink de recursos activos, R8 completo; confirmar nombres de tareas y directorios con el Gradle real. No sobrescribir `app/build.gradle.kts` con un archivo parcial.
2. Ejecutar una compilación limpia y reproducible con dependencias bloqueadas. Los comandos de CI adoptan la convención AGP `fossRelease` y deben verificarse con el proyecto base.

```sh
python3 -B -m unittest discover -s tools/release-audit -v
./gradlew :app:clean :app:assembleFossRelease --no-daemon --console=plain
python3 tools/release-audit/auditar_apk.py \
  --metadata app/build/outputs/apk/foss/release/output-metadata.json \
  --mapping app/build/outputs/mapping/fossRelease/mapping.txt
```

El script exige un APK sin filtros en el manifiesto de salidas AGP; cada APK declarado debe cumplir el límite. Comprueba presencia y tamaño no nulo de assets conocidos, CRC, bibliotecas nativas, coherencia de splits ABI, exclusiones editoriales conocidas y genera JSON con SHA-256, bytes comprimidos por grupo y ABI. El mapping se conserva privadamente por versión; el informe solo incluye su hash. El código 0 acredita exclusivamente el control de empaquetado; 1 indica incumplimiento; 2 indica auditoría bloqueada. No verifica firma APK, binarios nativos, identidad de la compilación mediante la firma, R8 efectivo ni validez semántica de los assets. La metadata y mapping deben proceder del mismo build limpio.

Identificar en el proyecto original la ruta real del paquete inicial del horario y añadir `--requerir-asset assets/<ruta-real>` al control (repetible). No hay datos de horario ni ruta de asset comprobables en este ZIP. Incluir otros paquetes offline obligatorios del proyecto original en el inventario de release antes de acreditar. Los assets privados, respaldos y borradores no deben distribuirse.

## Revisión R8 y pruebas de humo sobre release

| Componente | Prueba obligatoria después de compilar | Criterio de reglas keep |
|---|---|---|
| kotlinx.serialization | Decodificar catálogo y paquetes firmados reales, validar campos y errores | Conservar reglas de consumidor; agregar solo tipos realmente accedidos por reflexión si una prueba demuestra necesidad. |
| SQLCipher / SQLDelight | Crear base, cerrar, reabrir, migrar 7→8 y restaurar respaldo cifrado | Revisar reglas nativas y de consumidor, sin eliminar bibliotecas por ABI ni saltar cifrado. |
| PdfBox-Android | Importar PDF SIRA sintético conocido y verificar notas, periodos y errores | Verificar inicialización y recursos necesarios de PDF; no eliminar tablas/fuentes a ciegas. |
| Koin | Crear grafo, abrir todas las rutas, reiniciar proceso | Revisar puntos de entrada reales; no conservar todos los paquetes. |
| MapLibre | Abrir PMTiles en modo avión, usar zoom, marcadores y rutas A* | Conservar JNI y reglas de consumidor; comprobar cada ABI distribuida. |
| Memoria | Abrir nueve retos, lecturas, pasaporte, imágenes y navegación | Validar recursos referenciados por R y assets por nombre; no distribuir borradores. |
| Asuntos | Abrir ambas plantillas DOCX, exportar por SAF | Conservar assets de plantilla y dependencias requeridas. |

Registrar por cada caso: APK SHA-256, versión, dispositivo/ABI, Android, fecha, pasos, resultado y logs saneados. Comprobar la firma con `apksigner verify` sobre el artefacto firmado. Comparar el inventario con un build anterior equivalente cuando exista; no inferir ahorros a partir del ZIP de cambios. Revisar `mapping.txt`, `usage.txt`, configuración R8 efectiva y dependencias transitivas; si el build produce otros nombres, adaptar comandos. No usar reglas globales `-keep class ** { *; }`, `-dontwarn **` ni deshabilitar optimización para esconder fallos. No se añaden reglas R8 no verificadas en esta entrega.

## Local-first (ADR 0005)

- Mantener catálogos textuales, horario inicial y datos funcionales offline. No suprimir mapas requeridos, cifrado, bases o plantillas solo para alcanzar el objetivo. Reducir primero duplicados de desarrollo, dependencias no utilizadas y multimedia opcional después de medir.
- Si hace falta separar multimedia, conservar el paquete opcional firmado instalado en almacenamiento persistente y el acceso textual; no migrar datos esenciales a streaming ni caché evictable. Medir por separado APK, datos persistentes, paquetes descargados y caché.
- Probar arranque en modo avión, reinicio tras sincronización de noticias/horario, fallo a mitad de descarga, limpieza de caché, actualización del APK y conservación de datos privados. La actualización del horario en ejecución sigue pendiente de implementación.

## Evidencia de esta entrega

12/12 pruebas sintéticas Python del auditor; incluyen tamaño límite, variante, split, mapping, rutas, ZIP inválido, recursos ausentes, borradores y ABI. Regresión Memoria 257/266; nueve incidencias conocidas por archivos base ausentes. No se midió el APK, no se probaron las reglas keep efectivas ni se ejecutó Android. No se modificaron dependencias ni recursos runtime. Acreditación global: 59/121; intervención: 117/121. Siguiente: 16.4, perfiles base y rendimiento.
