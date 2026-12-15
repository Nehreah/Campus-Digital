# 17.32 — Cierre de implementación de Memoria

Estado: cierre de intervención funcional y regresión aislada; **no acreditado para release**. El ZIP es un parche acumulado, no el repositorio Android autónomo. Se conserva íntegro el catálogo editorial de trabajo y se mantiene vacío el catálogo de distribución. No se han autorizado nuevas fuentes, fotografías ni preguntas.

## Resultados ejecutados

| Control | Resultado |
|---|---|
| `python3 tools/memoria-build/regresion_jvm.py` | 16/16 ejecutores JVM de dominio, modelos y navegación (fixtures sintéticos); incluye los nueve modos educativos. |
| `python3 -m unittest discover -s tools/memoria-build -p test_cierre_memoria.py -v` | 8/8 controles nuevos. |
| `python3 -m unittest discover -s tools/memoria-build -v` | 257/266; un fallo de auditoría de integración y ocho errores de migración por falta de la base. |
| `python3 tools/memoria-build/catalogo_publico.py --verificar` | Catálogo público válido: 0 acontecimientos, revisión 1. |
| `python3 -m unittest discover -s tools/security-audit -v` | 0/9: falta `core/network/src/main/AndroidManifest.xml` durante la preparación de las pruebas. No se acredita seguridad global. |
| Recursos de Memoria | 15 recursos y 1 asset público; 77 766 bytes sin comprimir. Licencias declaradas GPL-3.0-or-later para los recursos originales del Zorrito y hashes comprobados por las pruebas previas reejecutadas. No equivale al tamaño del APK. |

La regresión JVM descubrió que `TestNavegacionMemoria.kt` conservaba la lista de siete accesos habilitados anterior a 17.29; se actualizó la expectativa a los ocho accesos, incluido Archivo, sin alterar rutas. Se amplía CI a toda la suite Python (Pillow 12.3.0 y CairoSVG 2.8.2, versiones utilizadas localmente; workflow remoto sin ejecutar). La prueba de migración abre la base histórica en solo lectura y falla explícitamente si falta; no crea una base 7 falsa.

El nuevo control SQLite compara el DDL real de 7→8 con las cuatro tablas de `8.db`, verifica columnas y nulabilidad del esquema de respaldo y conservación de una tabla sintética ajena a Memoria. No demuestra la migración de una base privada real ni el cifrado. No se han cambiado tablas, versión de esquema, permisos, contenido ni política de acceso.

## Matriz de validación pendiente sobre la base completa

| Área | Procedimiento de aceptación | Evidencia requerida |
|---|---|---|
| Integración | Aplicar el acumulado al repositorio original; ejecutar Gradle check y compilar ambos sabores. | Logs completos y revisión de dependencias bloqueadas. |
| Modo avión | Instalación limpia de prueba; apagar Wi-Fi y datos, revocar permisos opcionales. Abrir los ocho accesos de Memoria y el detalle desde datos sintéticos de prueba; repetir con caché válida y caché dañada. | Captura de estados, ausencia de peticiones propias de Memoria, retorno y recuperación. |
| Nueve retos | Ejecutar `CierreMemoriaTest` con catálogo público vacío y las pruebas previas con fixtures autorizados sintéticos; probar ayudas, opciones equivalentes, repeticiones, rotación, regreso, foco y navegación por teclado. | Reportes Compose en dispositivo y lista de incidencias por modo. |
| Migraciones | Recuperar `7.db` genuina; ejecutar pruebas 7→8 y cadena completa sobre perfil, tareas, anexos y progreso sintéticos; comprobar `PRAGMA integrity_check`, integridad y recuentos. | Reportes SQLDelight/JDBC y prueba Android SQLCipher. |
| Respaldo | Exportar/importar `.cdbak` nuevo y legado mediante SAF con datos sintéticos; comprobar claves incorrectas, truncamiento, cancelación y rollback. | Resultados del codec y SQL reales; verificar que copia antigua conserva progreso de Memoria y copia nueva lo restaura. |
| Privacidad | Confirmar registro voluntario, borrado limitado a Memoria, concurrencia de sellos y borrado, no almacenamiento de reflexiones ni respuestas, y efecto de copias ya exportadas. | Pruebas funcionales y revisión de almacenamiento privado. |
| Permisos | Revisar los manifiestos fusionados de Play/FOSS, permisos transitivos, políticas de respaldo y tráfico real. | Salidas `apkanalyzer`, informes de fusión y pruebas en dispositivos. |
| Licencias | Recuperar LICENSE del repositorio, inventariar dependencias y cartografía; revisar autorización artística, evidencias, actas, derechos y atribución fotográfica. | Inventario de licencias y actas editoriales. No publicar borradores ni fotografías retenidas. |
| Release | 16.3: R8 y APK FOSS ≤25 MiB. 16.4–16.5: verificaciones globales según PLAN, incluidas accesibilidad y rendimiento. | APK firmado de prueba, tamaño medido, logs de humo y evidencia en dispositivo. |

La prueba instrumentada nueva recorre los nueve modos del menú con el catálogo vacío; está escrita, no compilada ni ejecutada. Los contenidos históricos requieren autorización editorial. Los modos permanecen parciales (p. ej. arrastre limitado, fotografías no habilitadas, poses estáticas y variantes pendientes), según los contratos 17.24–17.31. La revisión editorial es independiente de la compilación.

## Reproducción local

Desde la raíz del repositorio base completo, después de aplicar el parche:

```sh
python3 -m venv .venv-memoria
.venv-memoria/bin/python -m pip install Pillow==12.3.0 CairoSVG==2.8.2
.venv-memoria/bin/python tools/memoria-build/catalogo_publico.py --verificar
.venv-memoria/bin/python tools/memoria-build/regresion_jvm.py
.venv-memoria/bin/python -m unittest discover -s tools/memoria-build -v
python3 tools/security-audit/auditar.py
python3 -m unittest discover -s tools/security-audit -v
./gradlew check --no-daemon --console=plain
./gradlew :app:assembleDebug --no-daemon --console=plain
```

El ejecutor JVM requiere `kotlinc` y `java` en PATH. Las pruebas instrumentadas se ejecutan con el dispositivo y variante correspondientes, sin datos reales de estudiantes. Los scripts no cambian conectividad ni permisos del dispositivo.

## Bloqueos y siguiente fase

Faltan wrapper y configuración Gradle, `7.db`, manifiesto de red y licencia raíz del proyecto original, entre otros archivos base. No se acreditan modo avión, compilación, SQLCipher, respaldo real, TalkBack, R8, presupuesto de APK, rendimiento ni auditoría integral de permisos. La acreditación se mantiene en 59/121; intervención parcial 116/121, M17 32/32. Siguiente desarrollo: **16.3 — Auditoría de R8 y tamaño**. No iniciar 7.1/16.6 hasta cerrar 17.32 y 16.3–16.5 según el plan.
