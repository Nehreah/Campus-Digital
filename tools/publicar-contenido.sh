#!/usr/bin/env bash
set -euo pipefail

# Script interactivo para actualizar y firmar noticias (docs/feed.json)
# y horarios (docs/horarios/<periodo>/) de Campus Digital.

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_DIR="$(cd "$SCRIPT_DIR/.." && pwd)"
DOCS_DIR="$REPO_DIR/docs"
FEED_JSON="$DOCS_DIR/feed.json"
FEED_SIG="$DOCS_DIR/feed.json.sig"
DEFAULT_SIRA_JSON="$REPO_DIR/tools/schedule-build/datos/Horarios_SIRA.json"

CLAVES_DIR="${CAMPUS_CLAVES_DIR:-$(cd "$REPO_DIR/.." && pwd)/.claves-campusdigital}"
CLAVE_PRIV="$CLAVES_DIR/campus.key"
CLAVE_PUB="$CLAVES_DIR/campus.pub"

cd "$REPO_DIR"

verificar_claves() {
  if [[ ! -f "$CLAVE_PRIV" || ! -f "$CLAVE_PUB" ]]; then
    echo "Error: No se encontraron las claves Ed25519 en $CLAVES_DIR"
    echo "Esperaba:"
    echo "  - $CLAVE_PRIV"
    echo "  - $CLAVE_PUB"
    exit 1
  fi
}

classpath_horario() {
  local ser_json ser_core stdlib
  ser_json="$(find "$HOME/.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlinx/kotlinx-serialization-json-jvm" -name "kotlinx-serialization-json-jvm-*.jar" ! -name "*sources*" ! -name "*javadoc*" | sort -V | tail -n 1)"
  ser_core="$(find "$HOME/.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlinx/kotlinx-serialization-core-jvm" -name "kotlinx-serialization-core-jvm-*.jar" ! -name "*sources*" ! -name "*javadoc*" | sort -V | tail -n 1)"
  stdlib="$(find "$HOME/.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib" -name "kotlin-stdlib-*.jar" ! -name "*all*" ! -name "*sources*" ! -name "*javadoc*" | sort -V | tail -n 1)"

  echo "$REPO_DIR/tools/schedule-build/build/libs/schedule-build.jar:$REPO_DIR/tools/feedctl/build/libs/feedctl.jar:$REPO_DIR/core/common/build/libs/common-jvm.jar:$REPO_DIR/core/domain/build/libs/domain-jvm.jar:$REPO_DIR/core/model/build/libs/model-jvm.jar:$ser_json:$ser_core:$stdlib"
}

compilar_herramientas_horario() {
  echo "Compilando herramientas de horarios..."
  ./gradlew --quiet :tools:schedule-build:jar :tools:feedctl:jar :core:common:jvmJar :core:domain:jvmJar :core:model:jvmJar
}

firmar_feed() {
  verificar_claves
  echo "Validando $FEED_JSON..."
  ./gradlew :tools:feedctl:run --quiet --args="validar \"$FEED_JSON\""
  echo "Firmando $FEED_JSON..."
  ./gradlew :tools:feedctl:run --quiet --args="firmar \"$FEED_JSON\" \"$CLAVE_PRIV\" --publica \"$CLAVE_PUB\""
  echo "Verificando firma..."
  ./gradlew :tools:feedctl:run --quiet --args="verificar \"$FEED_JSON\" \"$FEED_SIG\" \"$CLAVE_PUB\""
}

actualizar_noticia() {
  verificar_claves
  echo ""
  echo "=== Nueva entrada para docs/feed.json ==="
  echo "Tipo: 1) noticia  2) notificacion  3) alerta"
  read -rp "Elige tipo [1]: " tipo_op
  case "${tipo_op:-1}" in
    1) tipo="noticia" ;;
    2) tipo="notificacion" ;;
    3) tipo="alerta" ;;
    *) echo "Opción inválida"; exit 1 ;;
  esac

  echo "Nivel: 1) informativo  2) importante  3) critico"
  read -rp "Elige nivel [1]: " nivel_op
  case "${nivel_op:-1}" in
    1) nivel="informativo" ;;
    2) nivel="importante" ;;
    3) nivel="critico" ;;
    *) echo "Opción inválida"; exit 1 ;;
  esac

  read -rp "Título (máx 140 caracteres, sin correos ni teléfonos): " titulo
  if [[ -z "${titulo// }" ]]; then
    echo "El título no puede estar vacío."
    exit 1
  fi

  read -rp "Resumen (máx 400 caracteres): " resumen
  if [[ -z "${resumen// }" ]]; then
    echo "El resumen no puede estar vacío."
    exit 1
  fi

  read -rp "Cuerpo largo (opcional, Enter para omitir): " cuerpo
  read -rp "Enlace https:// (opcional, Enter para omitir): " enlace

  python3 - "$FEED_JSON" "$tipo" "$nivel" "$titulo" "$resumen" "$cuerpo" "$enlace" <<'PY'
import json, re, sys
from datetime import datetime, timezone

path, tipo, nivel, titulo, resumen, cuerpo, enlace = sys.argv[1:]
with open(path, "r", encoding="utf-8") as f:
    data = json.load(f)

ahora = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
nueva_version = int(data.get("version", 0)) + 1

slug = re.sub(r"[^a-z0-9]+", "-", titulo.lower()).strip("-")[:48] or "aviso"
entrada_id = f"{slug}-v{nueva_version}"

entrada = {
    "id": entrada_id,
    "tipo": tipo,
    "nivel": nivel,
    "titulo": titulo.strip(),
    "resumen": resumen.strip(),
    "publicado": ahora,
}
if cuerpo.strip():
    entrada["cuerpo"] = cuerpo.strip()
if enlace.strip():
    entrada["enlace"] = enlace.strip()

data["schema"] = 1
data["version"] = nueva_version
data["generado"] = ahora
data["kid"] = "k1"
entradas = data.get("entradas", [])
entradas.insert(0, entrada)
data["entradas"] = entradas

with open(path, "w", encoding="utf-8") as f:
    json.dump(data, f, ensure_ascii=False, indent=2)
    f.write("\n")

print(f"Entrada '{entrada_id}' agregada. Nueva versión del feed: {nueva_version}")
PY

  firmar_feed
}

actualizar_horarios() {
  verificar_claves
  echo ""
  echo "=== Actualizar paquete de horarios en docs/horarios/ ==="
  read -rp "Ruta al JSON del SIRA [$DEFAULT_SIRA_JSON]: " sira_json
  sira_json="${sira_json:-$DEFAULT_SIRA_JSON}"
  if [[ ! -f "$sira_json" ]]; then
    echo "Error: No existe $sira_json"
    exit 1
  fi

  local version_actual=0 version_sugerida=1
  local ultimo_manifiesto
  ultimo_manifiesto="$(find "$DOCS_DIR/horarios" -name "manifiesto.json" 2>/dev/null | sort | tail -n 1 || true)"
  if [[ -n "$ultimo_manifiesto" ]]; then
    version_actual="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1]))["version"])' "$ultimo_manifiesto" 2>/dev/null || echo 0)"
  fi
  version_sugerida=$((version_actual + 1))

  read -rp "Nueva versión del paquete de horarios [$version_sugerida]: " nueva_version
  nueva_version="${nueva_version:-$version_sugerida}"

  compilar_herramientas_horario
  local cp
  cp="$(classpath_horario)"

  java -cp "$cp" com.campusdigital.tools.horario.GenerarHorarioKt \
    "$sira_json" "$DOCS_DIR" --version "$nueva_version"

  local carpeta_periodo
  carpeta_periodo="$(find "$DOCS_DIR/horarios" -mindepth 1 -maxdepth 1 -type d | sort | tail -n 1)"
  echo "Firmando $carpeta_periodo..."
  local clave_texto
  clave_texto="$(tr -d '[:space:]' < "$CLAVE_PRIV")"
  java -cp "$cp" com.campusdigital.tools.horario.GenerarHorarioKt \
    firmar "$carpeta_periodo" "$clave_texto"
  echo "Firma escrita en $carpeta_periodo/manifiesto.json.sig"
}

refirmar_todo() {
  verificar_claves
  if [[ -f "$FEED_JSON" ]]; then
    firmar_feed
  fi
  local carpeta_periodo
  for carpeta_periodo in "$DOCS_DIR"/horarios/*/; do
    [[ -f "${carpeta_periodo}manifiesto.json" ]] || continue
    compilar_herramientas_horario
    local cp clave_texto
    cp="$(classpath_horario)"
    clave_texto="$(tr -d '[:space:]' < "$CLAVE_PRIV")"
    java -cp "$cp" com.campusdigital.tools.horario.GenerarHorarioKt \
      firmar "${carpeta_periodo%/}" "$clave_texto"
    echo "Firmado: ${carpeta_periodo}manifiesto.json.sig"
  done
}

publicar_git() {
  echo ""
  echo "=== Estado de Git en docs/ ==="
  git status --short docs/
  read -rp "¿Hacer commit y push de docs/feed.json* y docs/horarios/ a GitHub? [s/N]: " confirmar
  if [[ "${confirmar,,}" == "s" || "${confirmar,,}" == "si" || "${confirmar,,}" == "sí" ]]; then
    read -rp "Mensaje del commit [chore: actualizar feed y horarios firmados]: " msg
    msg="${msg:-chore: actualizar feed y horarios firmados}"
    git add docs/feed.json docs/feed.json.sig docs/horarios/
    git commit -m "$msg"
    git push
    echo "Publicado. GitHub Pages desplegará los cambios en unos momentos."
  else
    echo "Push omitido. Recuerda subir los cambios en docs/ cuando estés listo."
  fi
}

echo "=========================================="
echo "  Campus Digital — Publicador de contenido"
echo "=========================================="
echo "1) Agregar noticia / aviso / alerta y firmar (docs/feed.json)"
echo "2) Actualizar horarios desde SIRA y firmar (docs/horarios/)"
echo "3) Actualizar ambos (noticias + horarios)"
echo "4) Solo re-firmar archivos actuales en docs/"
echo "5) Salir"
read -rp "Elige una opción [1-5]: " opcion

case "$opcion" in
  1) actualizar_noticia; publicar_git ;;
  2) actualizar_horarios; publicar_git ;;
  3) actualizar_noticia; actualizar_horarios; publicar_git ;;
  4) refirmar_todo; publicar_git ;;
  5) exit 0 ;;
  *) echo "Opción no válida."; exit 1 ;;
esac
