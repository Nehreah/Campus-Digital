# Manual de actualización y firma de noticias y horarios (GitHub Pages)

La app **Campus Digital** descarga actualizaciones de noticias y horarios directamente desde tu sitio desplegado en GitHub Pages (`https://nehreah.github.io/Campus-Digital`) sin necesidad de recompilar el APK.

## Forma rápida (script interactivo)

Desde `Campus-Digital/`, ejecuta:

```bash
./tools/publicar-contenido.sh
```

El script te preguntará qué quieres actualizar (noticias, horarios o ambos), incrementará la `version` automáticamente, pedirá los datos por consola, firmará con Ed25519 usando tu clave privada fuera del repositorio y te ofrecerá hacer `git commit` + `git push`.

---

Por seguridad, la app verifica que cada archivo esté firmado con **Ed25519** usando la clave pública `k1` configurada en:
- `app/src/main/assets/noticias/configuracion_remota.json`
- `app/src/main/assets/horarios/configuracion_remota.json`

---

## 1. Dónde están las claves

Las claves se generaron **fuera del repositorio** (nunca deben subirse a GitHub):

- **Clave privada (secreta):** `/home/nehreah/Proyectos/Nostro Campus/.claves-campusdigital/campus.key`
- **Clave pública (`k1`):** `/home/nehreah/Proyectos/Nostro Campus/.claves-campusdigital/campus.pub`
  - Valor hexadecimal: `e09a5bdc9126da2c9d88b0782b73690d79407ee966fa5c52c6e66d2af2269e26`

> **Importante:** Haz una copia de seguridad segura de `campus.key`. Si la pierdes, tendrás que generar un par nuevo y actualizar `configuracion_remota.json` en la app (recompilando el APK una sola vez).

---

## 2. Cómo actualizar Noticias y Avisos (`docs/feed.json`)

1. Edita el archivo `Campus-Digital/docs/feed.json`.
2. **Reglas obligatorias del JSON:**
   - `"version"`: **siempre debe subir** (por ejemplo, de `1` a `2`, `3`, etc.). Si la versión no es mayor que la que ya tiene el teléfono, la app ignorará el archivo para evitar ataques de reversión (*rollback*).
   - `"generado"` y `"publicado"`: en formato ISO-8601 UTC (`YYYY-MM-DDTHH:MM:SSZ`).
   - `"kid"`: `"k1"`.
   - `"tipo"`: `"noticia"`, `"notificacion"` o `"alerta"`.
   - `"nivel"`: `"informativo"`, `"importante"` o `"critico"`.
   - **Sin datos personales:** no incluyas correos electrónicos ni números de teléfono en los textos (el validador los rechaza).
   - Tamaño máximo: 256 KB y máximo 200 entradas.

3. Valida y firma `docs/feed.json` ejecutando desde `Campus-Digital/`:

```bash
./gradlew :tools:feedctl:run --args='validar "/home/nehreah/Proyectos/Nostro Campus/Campus-Digital/docs/feed.json"'

./gradlew :tools:feedctl:run --args='firmar "/home/nehreah/Proyectos/Nostro Campus/Campus-Digital/docs/feed.json" "/home/nehreah/Proyectos/Nostro Campus/.claves-campusdigital/campus.key" --publica "/home/nehreah/Proyectos/Nostro Campus/.claves-campusdigital/campus.pub"'
```

4. Verifica la firma antes de subir:

```bash
./gradlew :tools:feedctl:run --args='verificar "/home/nehreah/Proyectos/Nostro Campus/Campus-Digital/docs/feed.json" "/home/nehreah/Proyectos/Nostro Campus/Campus-Digital/docs/feed.json.sig" "/home/nehreah/Proyectos/Nostro Campus/.claves-campusdigital/campus.pub"'
```

---

## 3. Cómo actualizar Horarios (`docs/horarios/<periodo>/`)

1. Reemplaza `Campus-Digital/tools/schedule-build/datos/Horarios_SIRA.json` con la nueva exportación del SIRA (o usa el archivo actualizado que tengas).
2. Genera `bloques.json` y `manifiesto.json` dentro de `docs/horarios/<periodo>/`, incrementando `--version` (por ejemplo, `--version 2` si la versión actual es `1`):

```bash
# Compila las herramientas si aún no están compiladas
./gradlew :tools:schedule-build:jar :tools:feedctl:jar :core:common:jvmJar :core:domain:jvmJar :core:model:jvmJar
```

Luego genera el paquete en `docs/` (cambia `2` por el nuevo número de versión):

```bash
CP="tools/schedule-build/build/libs/schedule-build.jar:tools/feedctl/build/libs/feedctl.jar:core/common/build/libs/common-jvm.jar:core/domain/build/libs/domain-jvm.jar:core/model/build/libs/model-jvm.jar:$(find ~/.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlinx/kotlinx-serialization-json-jvm/1.11.0 ~/.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlinx/kotlinx-serialization-core-jvm/1.11.0 ~/.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.3.20 -name '*.jar' | tr '\n' ':')"

java -cp "$CP" com.campusdigital.tools.horario.GenerarHorarioKt \
  "/home/nehreah/Proyectos/Nostro Campus/Campus-Digital/tools/schedule-build/datos/Horarios_SIRA.json" \
  "/home/nehreah/Proyectos/Nostro Campus/Campus-Digital/docs" \
  --version 2
```

3. Firma el manifiesto del periodo generado (por ejemplo `II-2026`):

```bash
CLAVE=$(tr -d "[:space:]" < "/home/nehreah/Proyectos/Nostro Campus/.claves-campusdigital/campus.key")

java -cp "$CP" com.campusdigital.tools.horario.GenerarHorarioKt \
  firmar \
  "/home/nehreah/Proyectos/Nostro Campus/Campus-Digital/docs/horarios/II-2026" \
  "$CLAVE"
```

Esto actualizará `docs/horarios/II-2026/manifiesto.json.sig`.

---

## 4. Publicar en GitHub Pages

Una vez firmados los archivos en `docs/`, súbelos a tu repositorio:

```bash
git add docs/feed.json docs/feed.json.sig docs/horarios/
git commit -m "chore: actualizar feed y horarios firmados"
git push
```

En cuanto GitHub Actions termine de desplegar `https://nehreah.github.io/Campus-Digital/`, la app podrá sincronizar los cambios automáticamente.
