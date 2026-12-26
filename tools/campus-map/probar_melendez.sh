#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
python3 tools/campus-map/verificar_psicoruta.py
command -v kotlinc >/dev/null || { echo "Falta kotlinc. No se han ejecutado las pruebas JVM." >&2; exit 2; }
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
base=core/model/src/commonMain/kotlin/com/campusdigital/core/model
feature=feature/campus/src/main/kotlin/com/campusdigital/feature/campus
kotlinc "$base"/academico/{BloqueHorario,PeriodoAcademico}.kt \
  "$base"/campus/EdificioCampus.kt \
  core/domain/src/commonMain/kotlin/com/campusdigital/core/domain/campus/RutasPeatonales.kt \
  "$feature"/CatalogoCampusUi.kt \
  "$feature"/melendez/{Campus,NavegacionCampus,Agenda,Seguimiento,Paquete}.kt \
  tools/campus-map/PruebasMelendez.kt -include-runtime -d "$work/prueba.jar"
java -jar "$work/prueba.jar"
