# Inventario de fotografías del campus — 11.6

La tabla se genera a partir de los archivos originales y sus manifiestos, no de supuestos sobre su procedencia. El ZIP base no incluye `Univalle/`, por lo que no existe un inventario real verificado en esta entrega.

## Preparación de cada edificio

En `<codigo> - .../imagenes/licencias.json`, registrar cada foto por su nombre exacto (incluida extensión). Ejemplo de estructura **no utilizable como atribución real**:

```json
{
  "foto.jpg": {
    "autor": "pendiente",
    "licencia": "pendiente",
    "fuente": "pendiente",
    "url": "https://example.org/",
    "fecha": "pendiente",
    "panoramica": false
  }
}
```

Sustituir todos los valores de ejemplo por datos respaldados por la fuente. No usar una licencia de software del repositorio para una fotografía ajena. No deducir autorización de que una imagen sea pública o esté publicada en un sitio institucional. La URL debe identificar la ficha o evidencia de procedencia; `fecha` conserva el dato documental disponible, no se inventa una fecha de captura. Para permisos individuales, conservar evidencia fuera del APK y no incluir información personal innecesaria. Verificar si la licencia permite redistribución y transformación (WebP, escalado), requisitos de atribución y restricciones de uso. Las referencias externas sin archivo local no son fotos autorizadas ni se descargan automáticamente.

## Generación

```bash
./gradlew :tools:campus-build:check :app:generarCampus
```

La tubería comprueba antes de convertir: correspondencia exacta de nombres entre imágenes y manifiesto, ausencia de metadatos vacíos o marcadores pendientes, URL HTTP(S) sin credenciales, tipo booleano de panorámica y ausencia de fotos de edificios proyectados o desconocidos. Los errores impiden publicar el nuevo catálogo a través de la tarea Gradle. No se modifica la fuente original.

Salida `campus/inventario_licencias.csv` dentro del directorio de assets generados: una fila por original, código, ruta relativa de origen, SHA-256 original, autor, licencia, fuente, URL, fecha, panorámica, rutas WebP y SHA-256 del detalle. Las cadenas potencialmente interpretables como fórmulas se protegen en CSV; los metadatos originales permanecen en JSON y SQLite. El estado de todas las filas es `revision_documental_requerida`: el software no verifica la titularidad ni la validez jurídica.

## Cierre

1. Revisar una por una las evidencias de permiso y la compatibilidad de las licencias; excluir material no autorizado.
2. Regenerar el catálogo y comprobar que cada foto de SQLite/JSON tiene una fila de inventario; verificar el hash del original y el detalle.
3. Confirmar que no quedan imágenes sin licencia o atribución, ni material proyectado.
4. Verificar créditos visibles en las futuras pantallas de fotos (M12); no declarar aprobación por el solo hecho de que el manifiesto sea válido.
5. Ejecutar las pruebas y conservar el inventario real revisado en documentación de publicación. Sin fuentes reales, 11.6 queda pendiente de validación integral.
