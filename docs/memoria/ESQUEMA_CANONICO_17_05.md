# 17.05 — Esquema canónico de Memoria (v1)

**Estado:** modelos y reglas Kotlin implementados; verificación JVM aislada. No es aún un formato de paquete de publicación ni una base de datos instalada. El atlas original se conserva sin cambios. La fase 17.06 realizará su extracción y asignará IDs persistentes; 17.07–17.14 revisarán contenido y referencias.

## Entidades y relaciones

| Entidad | Clave | Contrato |
|---|---|---|
| Acontecimiento | ID | Título, territorio, país opcional, fecha con precisión, revisión. |
| Fuente | ID | Autores, título, año, tipo, publicación, DOI, URL, cita APA, nota de acceso, revisión. |
| Afirmación | ID | Acontecimiento, texto, naturaleza (hecho, testimonio, interpretación, hipótesis), revisión. |
| Evidencia | afirmación + fuente | Papel (respaldo, contradicción, contexto), localizador y nota, revisión. |
| Medio | ID | Acontecimiento, fuente, ruta relativa, SHA-256, tamaño en píxeles, texto alternativo, atribución, licencia, derechos, revisión. |
| Lugar | ID | Territorio, descripción, fuente; coordenadas opcionales exclusivamente de lugares públicos confirmados. |
| Concepto | ID | Título, definición, fuente, revisión. |
| Vínculo conceptual | acontecimiento + concepto | Afirmación del mismo acontecimiento, explicación, revisión. |
| Vínculo territorial | acontecimiento + lugar | Referencias a entidades existentes. |
| Relación | origen + destino + tipo | Temporal, temática o antecedente documentado; fundamento, fuentes, revisión. No implica causalidad automática. |
| Alias histórico | ID original | Referencia directa al ID canónico existente; no cadenas ni ambigüedad. |

Los tipos están en `:core:model`, las reglas en `:core:domain`, ambas en `commonMain`, sin APIs Android ni nuevas dependencias. `CatalogoMemoria` es la raíz de agregación y distingue versión de esquema de revisión de contenido. Los IDs se limitan a 96 caracteres ASCII en snake_case, son únicos dentro de su tipo, y no se regeneran al modificar títulos. Los alias del atlas se asignarán y persistirán en la siguiente microfase. El modelo permite fechas gregorianas de año 1 a 9999, año/mes/día opcionales según precisión, intervalos y fechas desconocidas; se conserva la etiqueta original. El comparador utiliza año, mes y día conocidos y el ID como desempate; desconocidos al final. Las cotas de un intervalo son internas y jamás se muestran como días inferidos. El indicador aproximada es independiente de la precisión.

## Revisión y publicación

- `PENDIENTE`, `APROBADO`, `RETENIDO`, `RETIRADO`. Retención/retiro requieren nota; la revisión debe ser positiva. No se confunde el estado declarado con una comprobación histórica real.
- `validar(catalogo)` admite borradores incompletos en evidencia, pero no claves duplicadas, relaciones rotas ni estructuras inválidas. Una afirmación aprobada exige al menos una evidencia de respaldo aprobada con fuente aprobada; una evidencia aprobada exige localizador. Una fuente aprobada requiere cita y ruta de consulta (URL, DOI o nota de acceso). Un acontecimiento aprobado exige al menos un hecho aprobado. El contexto y la relevancia deben modelarse como afirmaciones, no como campos libres sin respaldo.
- `validar(catalogo, paraPublicacion = true)` exige aprobación de todos los registros con revisión y comprueba el estado de las entidades relacionadas. Los registros retenidos, pendientes y retirados no se incluyen en el paquete público; la futura migración preservará su identidad mediante un registro de bajas/alias separado del contenido publicable. En el catálogo editorial se resuelven los alias de retirados. No se implementa aún el proceso de proyección, revisión de privacidad ni empaquetado. No entregar el borrador como catálogo público.
- Las rutas multimedia se comprueban léxicamente; los hashes, licencias, dimensiones y derechos declarados deberán cotejarse contra archivos y documentos reales. Las URL admiten un subconjunto conservador de HTTPS con nombre de host ASCII y sin credenciales ni puertos. No se accede a la red desde este dominio. No se infiere causalidad ni se acepta una afirmación como verificada por el simple hecho de tener una URL.
- La validación de cambios de versión entre paquetes, serialización, límites de importación, protección de datos, verificación real de hashes, transacciones y conservación de marcadores se implementarán al construir los paquetes y el repositorio. La definición actual no introduce almacenamiento ni navegación nueva.

## Pruebas

`core/domain/src/commonTest/kotlin/com/campusdigital/core/domain/memoria/CatalogoMemoriaTest.kt`: 12 grupos con datos sintéticos, sin acontecimientos históricos inventados. En el entorno de trabajo se compilaron las fuentes Kotlin 1.9 JVM y se ejecutaron exactamente los cuerpos de los tests con `kotlin-test.jar`, retirando temporalmente las anotaciones JUnit y usando un lanzador `main` fuera del repositorio. Queda la ejecución normal de Gradle y validación multiplataforma.

Siguiente: extractor sin ejecución HTML, mapa persistente de identificadores originales, inventario de fichas y fuentes (17.06). No se cambia la ruta `historia` ni el estado de M16 diferido.
