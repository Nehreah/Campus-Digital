# 17.19 — Cronología histórica

## Implementación

- Activa la sección Cronologías dentro del grafo existente de Memoria. No crea otra barra de navegación ni modifica las rutas públicas.
- Lista vertical `LazyColumn`, orden cronológico estable por fecha parcial e ID, con fechas desconocidas al final. La fecha editorial se conserva literalmente; se señala si es aproximada, intervalo, año, mes, día o indeterminada. No se completan artificialmente meses ni días.
- Filtros combinables de territorio, década y tema; los intervalos coinciden con todas las décadas que atraviesan. Las décadas se derivan de fechas públicas; los temas, de vínculos públicos con afirmaciones y conceptos públicos coherentes. Los acontecimientos sin fecha tienen filtro propio. Los filtros pueden limpiarse y distinguen catálogo vacío de búsqueda sin resultados.
- Selección por ID canónico; se puede abrir el acontecimiento seleccionado en el Atlas provisional y regresar a Cronologías por la pila existente. La selección, los tres filtros y el estado de la lista son guardables. Se descarta la selección si deja de aparecer en los resultados. No se registra progreso automáticamente.
- Usa asset/caché privada, estados de carga y error con reintento, recuento real, etiquetas accesibles y controles táctiles de al menos 48 dp. El catálogo distribuido sigue vacío por falta de autorizaciones editoriales finales; no se incorporan datos sintéticos al APK. La pantalla de detalle definitiva corresponde a 17.20.

## Verificación en esta entrega

- 24 comprobaciones Kotlin/JVM aisladas de fechas, orden, filtros, estados editoriales, vínculos y límites aprobadas; seis comprobaciones de navegación también aprobadas, actualizadas para la nueva sección activa.
- Ocho pruebas estáticas nuevas de 17.19 aprobadas. Suite acumulada sobre el ZIP de modificaciones: 162 pruebas ejecutadas, 153 aprobadas, una falla y ocho errores. Se repitió la suite sobre el ZIP de entrada 17.18: 154 pruebas, 145 aprobadas, exactamente la misma falla y los mismos ocho errores. La auditoría requiere archivos Gradle de la base original y las pruebas de progreso requieren la tabla `perfil` de esa base; no están en este ZIP de superposición. No se inventan archivos originales ni se modifican las pruebas para ocultar los fallos.
- Tres pruebas instrumentadas nuevas escritas: combinación de filtros, restauración de scroll/selección y emisión del ID, y catálogo vacío. No compiladas ni ejecutadas; no se acredita restauración Android real, TalkBack ni modo avión.
- El paquete es acumulativo respecto de las 280 entradas de 17.18 y debe descomprimirse encima del proyecto original. No es un repositorio autónomo. Sin Gradle completo ni Android SDK verificado, no se acredita una microfase adicional.

Siguiente: 17.20 — Detalle histórico.
