# Plan operativo del mapa · CampusDigital v4

La implementación inicial usa el plano de PsicoRuta 04, conserva las cinco secciones y mantiene las consultas locales. Se entrega para integración y pruebas en Android. El código no se ha compilado en el entorno de preparación.

## 1. Dónde empieza cada función

| Entrada | Cambio existente |
|---|---|
| app, NavegacionPrincipal.kt y AgendaMapa.kt | Conectar Perfil, Carrera y Campus. Resolver el historial más reciente, cargar respaldo local y bloques privados, filtrar por matrícula mediante EmparejadorDeHorario. |
| feature/perfil, PantallaPerfil.kt | Recibir el minimapa como contenido independiente. Ocultarlo durante la edición. Queda fuera de la captura de la tarjeta de estudiante que se comparte. |
| feature/campus, PantallaCampus.kt | La app abre Mapa. Listado conserva catálogo, filtros y fichas. Puntos conserva la pantalla anterior con selección manual y sus datos independientes. |
| melendez/Agenda.kt | Resolver códigos y alias sin seleccionar un alias ambiguo. Calcular la sesión de la semana dentro del periodo. |
| melendez/Campus.kt | Adaptar la red del TSV al GrafoPeatonal de core:domain. El coste de los tramos de servicio se multiplica por 1,8. Los metros mostrados se recalculan con la geometría física de la ruta. |
| melendez/PanelMapa.kt y Plano.kt | Búsqueda, minimapa de 150 dp y plano de 330 dp. Doble toque para restablecer, arrastre, zoom y botones. Origen por portería o GPS voluntario. Acceso al directorio. |
| melendez/Seguimiento.kt | Filtrar precisión, antigüedad y lecturas fuera de orden. Verificar dos salidas sucesivas. El proveedor se comparte con la funcionalidad de ubicación existente. Las políticas de pausa exterior y llegada todavía requieren integración. |
| melendez/AlmacenPlano.kt, Paquete.kt, ControlDetalle.kt y FondoDetalle.kt | Verificar huella del TSV. Importar MBTiles desde el selector Android, comprobar tamaño y SHA antes de abrir el SQLite, instalar mediante temporal, leer en modo de solo lectura y convertir TMS a XYZ. Eliminar el detalle con confirmación sin borrar el plano básico. |

El código nuevo de mapa está en `feature/campus/src/main/kotlin/com/campusdigital/feature/campus/melendez/`. No se añadió un módulo Gradle, una biblioteca de mapas ni un origen de descargas. Las ubicaciones privadas no se escriben en el paquete cartográfico. La elección de portería se guarda localmente a nivel de instalación.

## 2. Datos y decisiones de integración

- El activo básico es `feature/campus/src/main/assets/psicoruta/melendez.tsv`. Debe funcionar desde la primera ejecución sin internet. Su huella fija los índices del grafo. Una sustitución exige repetir la auditoría geométrica y regenerar las reglas de exclusión.
- El detalle opcional, `docs/campus/psicoruta/melendez-v1.mbtiles`, ocupa 2.281.472 bytes. Copiarlo al dispositivo de prueba y usar Campus → Mapa → Importar. No se empaqueta como activo de la APK. Es la única revisión aceptada por el importador actual. El HTML incluye las imágenes para demostrar el detalle sin conexión.
- Las 95 fichas existentes se conservan en el catálogo original. El mapa de referencia tiene 70 destinos y coincide en 69 códigos. A2 y C7 se mantienen fuera del trazado por discrepancias. Las 26 fichas sin correspondencia conservan la consulta en Listado. Mantener distinguibles E22 (331) y E23 (331-A).
- Los 280 pares de prueba cubren el conjunto completo de datos, incluidos destinos bloqueados en la interfaz. El CSV usa los índices 0 Calle 13 sur, 1 Calle 13 norte, 2 Carrera 100 y 3 Calle 16. Un 1 en desvio_E20 indica que el trazado original utilizaba alguno de los dos nodos retirados. Los metros y el indicador de servicio corresponden a la alternativa.
- **Corrección a v3.** La prueba anterior añadía entradas vacías al diccionario de cruces al consultarlo, por lo que descartaba otros nodos en la segunda pasada. Al excluir exclusivamente 2187 y 2188, los 113 trayectos originales afectados conservan una alternativa en la red. El HTML y Kotlin excluyen esos nodos. No se ha certificado la transitabilidad física del desvío, las porterías ni las entradas.
- La fuente del TSV utiliza conexiones en ambos sentidos sin información completa de barreras, escaleras ni accesibilidad. No extrapolar este contrato al grafo dirigido de Puntos ni combinar sus índices. No anunciar rutas accesibles ni llegada al aula.
- Datos de © OpenStreetMap contributors, ODbL 1.0. Mantener atribución y referencia a https://www.openstreetmap.org/copyright . Comprobar derechos de distribución y procedencia de recursos antes de cualquier publicación. La fecha real de levantamiento sigue sin estar acreditada.

## 3. Orden de ejecución para el agente

1. **M0. Reproducir.** Confirmar los archivos del inventario, registrar versión de Java, SDK, Gradle, dependencias y dispositivo. Ejecutar primero las comprobaciones independientes. Conservar el APK histórico únicamente como antecedente. Comprobar si la navegación y las tareas de construcción ya han cambiado en la rama destino.
2. **M1. Compilar y contrastar.** Ejecutar las pruebas JVM y Android de abajo. Corregir problemas de compilación, estilo y análisis estático sin desactivar reglas. Verificar el A* real frente al CSV y cualquier diferencia de redondeo, sentidos o empate. Mantener la distancia ponderada exclusivamente como criterio interno. Aislar las reglas de sesión y el estado de pantalla de PanelMapa en un controlador pequeño si es necesario.
3. **M2. Completar interacción.** Probar el recorrido Perfil → Ampliar → Campus → Volver, Carrera → edificio → ficha y regreso, cambio de pestaña y recreación. Transferir también el origen y la vista previa al ampliar. El enlace inicial transporta el código del edificio. Al recargar la matrícula, distinguir ausencia de horario y fallo de lectura, invalidar la sesión y evitar sugerencias desactualizadas. Guardar la pausa por cita y la portería por perfil si hay más de uno. Mantener el minimapa separado del editor y de compartir.
4. **M3. Seguimiento y energía.** Mantener GPS manual mientras se validan los accesos. Implementar las pausas de 15, 45 o 120 segundos fuera del campus sin listener entre mediciones. Cumplir el contrato de cercanía de hasta 12 m y precisión de hasta 12 m sostenidas 4 segundos, con intervalo máximo de 30 segundos. Para seguimiento voluntario previo a clase exigir opt-in independiente, una clase inequívoca y trayecto revisado. Detener al ocultar el mapa o cambiar de perfil. No escribir coordenadas ni solicitar ubicación de fondo.
5. **M3. Actualización.** Implementar actualización opcional con canal propio, manifiesto verificado y rollback. Respetar Solo local. Separar el paquete de Noticias y Horario. Verificar incidencias de A2, C7, E20, puertas y finales compartidos antes de promover una nueva revisión. Mantener la copia local anterior si ocurre un error.
6. **M4. Cierre.** Medir arranque, uso de memoria, tiempos de cuadro con zoom y desplazamiento, GPS y tamaño de APK release. El dibujo inicial aún construye rutas de dibujo por fotograma. Medir y reutilizar geometrías si hay regresión. Probar tema oscuro, fuentes grandes, TalkBack, rotación y teclado. Documentar el resultado del piloto y los casos pendientes de campo antes de eliminar cualquier alternativa previa.

## 4. Verificación ejecutable

Usar la raíz del proyecto. El proyecto declara JDK 21, compileSdk 37 y Gradle 9.5.0 mediante wrapper. Para la batería JVM independiente hace falta kotlinc compatible con el proyecto. Usar las versiones del repositorio y no reescribir locks sin justificar diferencias.

```bash
python3 -B tools/campus-map/verificar_psicoruta.py
for suite in campus-map integration-audit quality-audit release-audit
do
  python3 -B -m unittest discover -s "tools/$suite" || exit 1
done
bash tools/campus-map/probar_melendez.sh
./gradlew :feature:campus:compileDebugKotlin :app:assembleFossDebug --console=plain
./gradlew :app:testFossDebugUnitTest :core:domain:allTests
./gradlew :app:connectedFossDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.campusdigital.campus.MapaMelendezTest
./gradlew :app:connectedFossDebugAndroidTest
./gradlew check :app:assembleFossRelease
```

Si una variante cambia, consultar `./gradlew :app:tasks --all` y `./gradlew :feature:campus:tasks --all` y registrar los nombres reales. La prueba instrumentada cubre el enlace E26-2003, la portería norte, la parada y el listado sin catálogo. La prueba JVM compara los pares de rutas, cancelación, reloj, alias, GPS y un intento de sobrescribir el detalle con datos truncados. El verificador Python no sustituye ninguna de ellas. No usar `--generar` para silenciar un fallo del CSV.

## 5. Casos de aceptación manual

| Caso | Resultado esperado |
|---|---|
| Instalación sin red ni matrícula | Plano básico y directorio disponibles. Cero solicitudes de ubicación al abrir. |
| Lunes a las 9:29, 9:30, 9:47 y 10:00 para clase a las 10:00 | Sin sugerencia de recorrido, sugerencia a 30 minutos, 13 minutos restantes y sesión en curso. Sin GPS automático. |
| Dos clases simultáneas y edificio desconocido | Elección explícita. Nunca inferir un destino de la primera fila. |
| Calle 13 norte hasta E22 y E26 | Referencia aproximada de 1.117 y 1.212 metros respectivamente. Ambos recorridos evitan los nodos retirados. |
| A2, C7, E23 y B18 | Sin navegación en los dos primeros. Aviso de final compartido en E23. En B18 también indicar distancia superior a 12 m al contorno. |
| GPS denegado, impreciso, al fondo y al volver | Portería manual utilizable. Sin listener oculto. Sin ubicaciones residuales al cambiar de sesión. |
| Detalle válido, truncado, importación interrumpida y borrado | Capa de detalle válida independiente. No sustituir una copia buena por otra inválida. El básico permanece disponible. |
| Puntos, Memoria, perfil y archivo de tareas | Mantener las rutas anteriores y los datos privados. La imagen compartida de perfil no debe contener el mapa. |

## 6. Estado de esta entrega

Se ejecutaron 90 casos Python del proyecto y una verificación independiente de geometría, 499 teselas y 280 recorridos. Se compararon las distancias de la referencia y del HTML. Se comprobó que el parche se puede aplicar y revertir sobre la base indicada. Gradle no pudo descargar su distribución en el entorno de preparación. No había compilador Kotlin independiente. Quedan pendientes compilación, pruebas JVM, instrumentación Android, rendimiento y validación física. El prototipo del navegador usa una agenda ficticia y simula la ubicación.
