# Acumulado 05 — Tamaño, iconos y compilación de prueba

## Diagnóstico medido en el APK histórico
El APK debug original pesa 93.014.042 bytes (88,70 MiB). Dentro de él, MapLibre suma 50.340.368 bytes en cuatro ABI, DEX 27.832.580 bytes, SQLCipher 7.684.608 bytes y recursos de terceros bajo org/ 4.150.840 bytes. Son cifras del binario original, no de una compilación nueva. No se atribuyen los 27,83 MB de DEX exclusivamente a iconos.

## Cambios efectivos de código
- Se reemplazaron las referencias a Material Icons Extended en 15 archivos Kotlin por 24 glifos vectoriales propios en `core/designsystem/iconos/IconosCampus.kt`. Se conservan los significados, descripciones accesibles existentes y tipos ImageVector, aunque cambia ligeramente la estética de los iconos. Se quitaron las declaraciones directas en 12 módulos y la entrada del catálogo de versiones. Se evita construir todo el catálogo de glifos.
- Se conserva el mapa Canvas del acumulado 04, los datos offline, SQLCipher, PDFBox y los recursos de fuentes/codificaciones: no se recorta seguridad ni la importación de PDF. La reducción DEX adicional debe medirse con un APK real.
- El inventario Maven de release rechaza dependencias MapLibre y Material Icons Extended si todavía aparecen tras resolver Gradle.
- El auditor de empaquetado exige un paquete inicial de horarios con manifiesto y hash de bloques, y la base Campus con cabecera SQLite y hash correcto. Los gates de release de 25 MiB, contenidos autorizados de Memoria y ausencia de material editorial se mantienen.
- Se incorpora un flujo de prueba separado para APK FOSS debug por ABI. Puede comprobar un catálogo de Memoria estructuralmente válido aunque no tenga hechos autorizados, pero nunca acredita publicación; no altera el criterio editorial del release.

## Compilar y obtener la APK para un dispositivo
### Local, con Android SDK y JDK 21
Desde la raíz:
```bash
# Verificar la ABI de un dispositivo autorizado conectado por USB, si ADB está disponible:
adb shell getprop ro.product.cpu.abi
# Ejemplo ARM64 (ajustar la ABI según el equipo):
./gradlew :app:assembleFossDebug -PcampusAbi=arm64-v8a --write-locks --no-daemon
# Revisar los lockfiles generados, no editar sus versiones manualmente.
git diff -- '*gradle.lockfile'
./gradlew :app:assembleFossDebug -PcampusAbi=arm64-v8a --no-daemon
python3 tools/release-audit/auditar_debug.py --metadata app/build/outputs/apk/foss/debug/output-metadata.json --abi arm64-v8a
```
La ruta exacta del APK generado se declara en output-metadata.json. El archivo se firma para pruebas mediante el sistema de debug de Android; no se distribuye públicamente. Una APK con firma distinta no puede actualizar una instalada sin la misma clave; no desinstalar ni borrar datos sin preservar una copia y comprobar la migración.

### GitHub Actions
Se añadió `.github/workflows/apk-pruebas.yml` (manual, permisos de solo lectura, sin publicación). Una vez integrado el proyecto en el repositorio y disponible el workflow en la rama por defecto: Actions > APK de pruebas local-first (FOSS) > Run workflow > elegir ABI. Si compila y pasa auditoría y verificación de firma, el job conserva la APK debug como artefacto, junto con diagnóstico y diff de locks para revisión. No escribe ni publica en el repositorio. Los resultados, costes y minutos dependen de la cuenta y la configuración de Actions. No se ejecutó este flujo en la sesión actual. Si falla, los logs y el artefacto diagnóstico permiten continuar.

Para producción: regenerar locks de todas las variantes relevantes, compilar release FOSS y Play, verificar inventarios resueltos, R8, firma, pruebas Android y medir el APK universal. El uso de una ABI en el APK debug no equivale a una auditoría universal. En Play se estudiará AAB como ruta de distribución por dispositivo, conservando FOSS.

## Validación
34 pruebas Python de release, 21 de cartografía, 12 de integración y 13 de calidad aprobadas (80). Preflight de fuentes base correcto. El YAML del workflow se pudo analizar. No se ejecutaron las pruebas Kotlin/Android, ni GitHub Actions. El intento de Gradle falla antes de compilar: no se puede descargar la distribución 9.5.0 por falta de acceso de red. Por ello los lockfiles históricos (incluidos iconos y MapLibre) no se regeneraron, la migración no está acreditada por Gradle y no hay APK nueva ni peso efectivo. No se presupone que R8 elimine una cantidad dada de código.

Memoria continúa pendiente de autorización editorial. El [acumulado 04](ACUMULADO_04.md) conserva instrucciones y vista real del mapa.
