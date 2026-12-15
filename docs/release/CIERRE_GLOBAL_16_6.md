# 16.6 — Acta de cierre de intervención e integración global

Fecha: 15 de diciembre de 2026. Entrada: CampusDigital_acumulado_7_1.zip. Salida: acumulado 16.6. Las 121 microfases han recibido intervención; se conservan las 59 acreditaciones históricas del plan, sin revalidarlas sobre el APK actual. No se autoriza publicación.

## Integración segura con el repositorio original

1. Recuperar el repositorio original completo y su commit de partida. Comprobar que no haya cambios sin guardar. Crear una rama de integración, sin modificar `main` ni reemplazar archivos de configuración por plantillas inventadas.
2. Descomprimir el acumulado en un directorio separado, no directamente sobre el árbol de trabajo. Verificar `python3 tools/integration-audit/verificar.py entrega docs/release/INVENTARIO_16_6.json` desde ese directorio. El inventario cubre todos los archivos de esta entrega salvo el propio inventario; es un control de integridad, no una firma de autenticidad.
3. Comparar cada ruta con el repositorio original (incluyendo `.github`); incorporar los archivos nuevos y fusionar los modificados preservando las modificaciones propias, configuración, recursos y archivos base ausentes del ZIP. No ejecutar sincronizaciones con borrado. Revisar `git diff` y archivos no rastreados antes de confirmar. El ZIP es un conjunto acumulado de cambios, no un repositorio autónomo ni un APK.
4. Ejecutar `python3 tools/integration-audit/verificar.py preflight` en el árbol integrado. La presencia de archivos es necesaria pero no suficiente; revisar configuración, locks, módulos y recursos reales. Ejecutar pruebas locales y `./gradlew check --no-daemon`, compilar ambas variantes y ejecutar pruebas instrumentadas en dispositivos representativos. No saltar pruebas fallidas.
5. Priorizar actualización de horario local-first antes de release. Confirmar el contrato del paquete inicial, claves y endpoint editorial reales, periodo y versión firmados. Separar paquetes públicos de datos privados; activar por transacción, conservar última versión válida, ajustes manuales y otros periodos. No inventar endpoints ni claves. Aplicar ADR 0005.

## Reproducibilidad del APK FOSS

- Fijar commit, wrapper, JDK, SDK, locks, recursos y entradas de contenido; no usar claves release en CI pública ni añadirlas al ZIP. Registrar versiones y hashes de entradas. Construir dos veces desde árboles limpios independientes, sin compartir salidas de compilación y con la misma configuración reproducible. Usar la misma condición de firma; si se compara sin firmar, registrar explícitamente que no se ha acreditado la reproducibilidad del binario firmado.
- Guardar ambos APK fuera del árbol de build, junto con sus registros de compilación y los informes de R8, presupuesto y firma. Ejecutar `python3 tools/integration-audit/verificar.py comparar-apk /ruta/build-a.apk /ruta/build-b.apk`.
- Exigir igualdad SHA-256 del archivo completo. El comparador también identifica entradas ZIP distintas; igualdad de entradas sin igualdad binaria no cuenta como reproducibilidad. El comparador no prueba que ambos archivos provengan de compilaciones independientes ni valida su firma o procedencia: conservar los registros de build y verificar con las herramientas Android oficiales.
- Ejecutar el auditor de 16.3 sobre las salidas reales; máximo 25 MiB, sin sacrificar recursos locales. Ejecutar rendimiento y perfiles base (16.4), accesibilidad y SBOM/OSV (16.5), permisos fusionados y respaldo (16.1–16.2).

## Resultados de esta sesión en el ZIP parcial

| Suite | Resultado | Alcance |
|---|---:|---|
| Memoria Python | 257/266 | 8 errores por ausencia de 7.db y 1 fallo por integración Gradle incompleta |
| Seguridad Python | 0/9 | manifiesto core/network ausente; no se ha ejecutado una auditoría completa |
| Memoria JVM | 16/16 ejecutores | modelos puros, no Android |
| Release/publicación | 20/20 | datos sintéticos y documentación |
| Rendimiento | 12/12 | sintético, sin ADB |
| Calidad | 12/12 | sintético y contratos |
| Grafo Campus | 10/10 | sintético |
| Editor local JS | 1/1 ejecutor | pruebas del editor |
| Integración global | 12/12 | comparación y controles sintéticos |

Preflight detecta 11 archivos base ausentes (lista reproducible en JSON por el comando). No hay APK ni dispositivo disponible. El número de pruebas no representa cobertura funcional global. Los datos históricos del CHANGELOG no son resultados nuevos de esta sesión.

## Bloqueos y orden de aceptación

| Prioridad | Bloqueo | Criterio para cerrar |
|---|---|---|
| P0 | Proyecto base y Gradle | Preflight y compilación completa; recuperar 7.db, resolver regresiones y manifiestos |
| P0 | Horario actualizable | Implementación y pruebas LF01–LF05, sin reinstalar ni enviar datos privados |
| P0 | Seguridad y privacidad | SQLCipher, restauración, permisos fusionados, tráfico y formulario de datos revisados |
| P0 | Contenido | Catálogos y cartografía instalados, licencias y aprobación editorial; bancos históricos públicos aún vacíos |
| P0 | Release | Doble compilación, R8, firma, tamaño, compatibilidad nativa, SBOM y OSV reales |
| P1 | Experiencia | TalkBack, escalado, gestos, navegación, perfiles base y rendimiento real |
| P0 | Publicación | Titular autorizado, política definitiva, contacto oficial, pruebas cerradas aplicables y aprobación de todos los gates |

## Matriz local-first transversal (sin acreditar)

- Perfil, historial, tareas, recordatorios, Pasaporte: crear datos de prueba sin conexión, cerrar proceso, reiniciar, limpiar solo caché, verificar persistencia, editar y respaldar/restaurar. No confundir limpiar caché con borrar datos.
- Noticias y objetos perdidos: actualizar catálogo firmado, desconectar, comprobar persistencia y fecha de última actualización; simular 304, timeout, interrupción, firma inválida, rollback de versión, disco lleno y revocaciones autorizadas.
- Horario: repetir por periodo, comprobar bloques manuales, selección de materias y periodos anteriores; actualizar sin reinstalación. Actualmente es requisito pendiente de código integrado.
- Campus y Memoria: probar catálogo, búsqueda, mapas instalados, navegación y los nueve retos offline con datos de prueba autorizados; mostrar estados vacíos legítimos sin ocultar otras funciones.
- Actualización de app y Bluetooth: continuar uso local sin red; no declarar éxito remoto sin confirmación; probar migraciones reales y transferencias voluntarias.

Registrar cada caso con commit, variante, versión de Android, dispositivo, estado de red, entradas, resultado y evidencia sin datos personales. Ver también `docs/publicacion/PRUEBAS_CERRADAS.md`, `SEGURIDAD_DATOS.md` y ADR 0005. La lista de publicación sigue abierta; ninguna medición o aprobación se presume.
