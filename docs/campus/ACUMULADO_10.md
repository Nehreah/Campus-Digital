# Acumulado 10 — Pendientes avanzados: Campus y Memoria

## Campus
- El mapa vectorial local del campus Meléndez se conserva, con vista completa inicialmente y seguimiento GPS voluntario.
- Se incluyeron dos vías de uso compartido OSM con permiso peatonal explícito (8 tramos y 8 nodos adicionales). No se añadieron conexiones inventadas.
- El grafo actualizado contiene 397 nodos, 394 tramos y 14 componentes. El filtro sin escaleras produce 19 componentes; no certifica accesibilidad.
- La selección visual, origen GPS y destino aproximado priorizan nodos alcanzables respetando sentido y escaleras. Si los puntos no conectan, se impide calcular y se explica el motivo.
- Persisten 7 accesos candidatos no verificados; sin entrada de edificio certificada. La aplicación no dibuja conexiones directas a edificios o GPS.
- Cobertura: `COBERTURA_RUTAS_10.json`. Falta inspección física de conexiones y accesos.

## Memoria
El usuario autorizó **temporalmente** los 48 candidatos del lote para revisarlos en la aplicación. No constituye una ratificación de las fuentes o aprobación editorial definitiva. El catálogo temporal es independiente del público, solo en la compilación debug, conserva hashes y se regenera con:
```
python tools/memoria-build/catalogo_revision_temporal.py
python tools/memoria-build/catalogo_revision_temporal.py --verificar
```
La versión temporal está en `feature/historia/src/debug/assets/memoria/catalogo_revision.json`, con 48 acontecimientos, 48 afirmaciones, 69 evidencias y 49 fuentes. El catálogo público sigue intacto (0 aprobaciones definitivas). No se promocionaron los 2 candidatos excluidos, ni conceptos, relaciones o medios pendientes.

En Historia, abrir **Revisión editorial temporal > Revisar acontecimientos**. Cada ficha puede consultarse; el interruptor oculta o restaura localmente la ficha y su contenido asociado. **Copiar IDs ocultos** permite comunicar las bajas para la próxima compilación. Estas decisiones se conservan en el dispositivo, pero no modifican el fichero fuente ni el catálogo de otros dispositivos. No se guarda el catálogo temporal en el caché público.

En **Historia > Retos y prácticas > Historia**, se incorporan bancos generados provisionalmente para Huellas del tiempo, Adivina la época, Detective de archivo y Hecho o interpretación. Se omiten temas violentos por precaución y fechas aproximadas cuando corresponde; las sesiones siguen los validadores existentes. El banco de clasificación contiene hechos respaldados, sin variedad en las clases de respuesta; los 18 ejercicios de práctica son la alternativa pedagógica. Los otros cinco modos históricos siguen pendientes de fichas, conceptos, relaciones o evidencias específicas. El menú conserva sus indicadores y el aviso temporal.

Los cambios no alteran noticias, horarios o sus mecanismos independientes; no se inició optimización.

## Verificación
- 22 pruebas Python de cartografía aprobadas.
- Memoria: 269 pruebas, 267 aprobadas, 2 incidencias previas por CairoSVG ausente y versión Pillow distinta a la del manifiesto multimedia.
- Generación y comparación de ambos catálogos correctas.
- Se agregaron pruebas Kotlin de conectividad dirigida. No pudieron ejecutarse: el entorno no dispone de Android SDK ni compilador Kotlin y la descarga de Gradle está bloqueada. No se generó APK en este acumulado.
