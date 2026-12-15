# 17.22 — Rutas y reflexiones (avance parcial)

## Experiencia

Lecturas ofrece cuatro capítulos originales de orientación general: fuentes, hechos e interpretaciones, memoria y perspectivas, diálogo y convivencia. Se pueden abrir en cualquier orden, sin examen, requisito, puntuación ni adhesión ideológica. No son resultados del manuscrito ni se les atribuye una autoría bibliográfica externa.

Rutas temáticas agrupa por concepto público, con definición, referencia APA, vínculo explicativo, afirmación tipificada y evidencias localizadas. Cada paso abre el detalle histórico; regresar conserva el estado de interfaz mediante los mecanismos de navegación existentes. El orden es cronológico referencial, no causal. La lectura no depende de que se active el progreso. En ausencia de contenido aprobado aparece un estado vacío; Lecturas generales continúa accesible sin catálogo.

## Separación editorial

Se preserva íntegro `content/memoria/editorial/marco_manuscrito_17_13.json`, incluidas las seis rutas propuestas y la ampliación de problemáticas. Es material pendiente o retenido y no se incorpora al APK. El constructor utiliza únicamente conceptos, fuentes, vínculos, acontecimientos y afirmaciones aprobados con evidencia válida a través de `CatalogoMemoria.detalle`. No carga directamente las preguntas, actividades ni síntesis retenidas. La integración específica de esas rutas, de sus lecturas complementarias y de los ejes E/I/M/P/Z y narrativa requiere autorización, una representación pública explícita y pruebas adicionales; no se presentan como hallazgos generalizables. El catálogo público permanece vacío.

## Privacidad

Reflexiones de hasta 2.000 caracteres, completamente opcionales, en memoria de la composición (`remember`, no `rememberSaveable`), con borrado explícito. Pueden desaparecer al desplazarse, cerrar el capítulo, cambiar de ruta, navegar o recrear la pantalla. No se guardan en la base, copias, registros, portapapeles ni red por esta implementación. El teclado del dispositivo mantiene sus propias políticas; no se garantiza su privacidad. El estado de selección y desplazamiento de interfaz puede ser restaurado por Android, pero no se registra un historial temático ni se genera perfil político.

El interruptor de progreso empieza desactivado; activarlo consulta las marcas y permite marcar explícitamente como leído un capítulo general. Solo se almacena el ID estable de ese capítulo y los datos mínimos del repositorio de progreso existente; no se guardan notas, temas elegidos ni respuestas. Desactivar el interruptor no elimina marcas anteriores: el borrado global se realiza en Pasaporte. Las rutas históricas no registran progreso automáticamente. El detalle histórico conserva su mecanismo voluntario previo.

## Verificación

Desde la raíz, con Kotlin/JVM disponible:

```sh
F=feature/historia/src/main/kotlin/com/campusdigital/feature/historia
M=core/model/src/commonMain/kotlin/com/campusdigital/core/model/memoria
kotlinc "$M/CatalogoMemoria.kt" "$F/ModeloDetalleMemoria.kt" "$F/ModeloRutasMemoria.kt" tools/memoria-build/TestRutasMemoria.kt -include-runtime -d /tmp/rutas.jar
java -jar /tmp/rutas.jar
python -m unittest discover -s tools/memoria-build -p 'test_*.py'
```

18 comprobaciones Kotlin aisladas aprobadas; ocho pruebas estáticas nuevas aprobadas. Suite del ZIP: 177/186; una falla de auditoría por archivos de integración ausentes y ocho errores por ausencia de la tabla base `perfil`. Dos pruebas instrumentadas nuevas escritas, no ejecutadas. El test aislado anterior de navegación se actualiza para incluir Biblioteca, Lecturas y Rutas. No se acredita una nueva microfase sin compilar y validar Android. No se añade ninguna dependencia, migración, permiso ni archivo multimedia.

Pendientes: revisión pedagógica, autorización editorial, rutas específicas del manuscrito, verificación de accesibilidad, notas temporales y restauración de navegación en Android, integración SQLCipher y compilación Gradle sobre el proyecto original.

Siguiente: 17.23 — motor educativo determinista.
