# Editor local del catálogo de CampusDigital (11.5)

Herramienta de escritorio en HTML, CSS y JavaScript sin dependencias ni servidor. No añade bibliotecas al APK ni requiere un módulo Gradle separado. Sustituye al `catalogo.html` mencionado en el plan, que no estaba presente en el ZIP.

## Flujo de trabajo

1. Con las fuentes originales instaladas, ejecutar `./gradlew :app:generarCampus` desde la raíz (en Windows `gradlew.bat :app:generarCampus`). El resultado se encuentra en `app/build/generated/assets/campus/campus/edificios.json`.
2. Abrir `tools/catalogo-editor/catalogo.html` en un navegador de escritorio moderno. Mantener los dos archivos JS junto al HTML. No se necesita internet.
3. Importar **edificios.json** (schema 1). Si ya existe `_fuentes_datos/correcciones_catalogo.json` en el directorio fuente, importarlo también **antes** de editar; de lo contrario la exportación podría omitir correcciones previas.
4. Buscar por código o nombre, filtrar por zona, editar la ficha y pulsar «Validar y guardar cambios». El formulario permite nombre, descripción, dependencias, categorías, fuentes y coordenadas con precisión y método. Las coordenadas son opcionales y se restringen al mismo rango que el migrador de Meléndez. Código, zona, número y ambos estados son de solo lectura; no se resuelve B6–B12 ni se inventa D11.
5. Exportar `correcciones_catalogo.json`. Revisar el diff y copiarlo a `content/campus/fuentes/_fuentes_datos/` o al `_fuentes_datos/` de la carpeta externa `Univalle/` efectivamente usada por Gradle. Guardar una copia del archivo anterior antes de reemplazarlo. El editor no escribe directamente en el disco ni sincroniza datos.
6. Volver a ejecutar `:app:generarCampus`. El lector Kotlin aplica las correcciones antes de la auditoría, la salida JSON y SQLite/FTS. No se edita la base generada directamente. Para retirar una corrección, eliminar su campo del JSON y regenerar. Si se modifican categorías o nombres, revisar coherencia semántica manualmente; las categorías explícitas del parche prevalecen sobre las derivadas de los datos originales.

El archivo de correcciones tiene `schema: 1` y un objeto `correcciones` indexado por código. Solo incluye campos editados y correcciones anteriores importadas. Una edición inválida, un código desconocido o un campo no permitido impide la generación. No certifica veracidad de fuentes ni licencias de fotografías. No usar datos personales en las fichas.

## Pruebas

- `node tools/catalogo-editor/catalogo.test.js` (Node moderno, sin paquetes).
- `./gradlew :tools:campus-build:test --tests '*CorreccionesCatalogoCampusTest'` (pruebas Kotlin).
- Validación integral: importar catálogo real, editar un edificio, exportar, regenerar, comprobar `edificios.json`, `campus.db` y resultados FTS; repetir conservando correcciones anteriores. No aprobar 11.5 sin completar este paso.
