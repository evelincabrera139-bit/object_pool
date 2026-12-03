#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# generar-diagramas.sh — Exporta los diagramas UML de docs/uml a PNG y SVG.
#
# Fuentes oficiales: docs/uml/*.puml (PlantUML).
#   1) Si PlantUML está instalado (comando "plantuml" o variable PLANTUML_JAR),
#      se exporta directamente desde los .puml.
#   2) Si no, se usan las fuentes equivalentes de docs/uml/exportacion/
#      (Graphviz para clases, paquetes y casos de uso; Python para secuencia).
#
# Uso:  ./scripts/generar-diagramas.sh
#       PLANTUML_JAR=/ruta/plantuml.jar ./scripts/generar-diagramas.sh
# ---------------------------------------------------------------------------
set -euo pipefail
source "$(dirname "$0")/comun.sh"

UML="$RAIZ/docs/uml"
EXPORTACION="$UML/exportacion"

titulo "Generando diagramas UML"

# --- Opción 1: PlantUML -------------------------------------------------------
if command -v plantuml >/dev/null 2>&1 || [ -n "${PLANTUML_JAR:-}" ]; then
  if command -v plantuml >/dev/null 2>&1; then
    PLANTUML=(plantuml)
  else
    PLANTUML=(java -Djava.awt.headless=true -jar "$PLANTUML_JAR")
  fi
  "${PLANTUML[@]}" -charset UTF-8 -tpng "$UML"/*.puml
  "${PLANTUML[@]}" -charset UTF-8 -tsvg "$UML"/*.puml
  echo "  ✔ Exportados con PlantUML desde docs/uml/*.puml"
  exit 0
fi

# --- Opción 2: Graphviz + Python (sin PlantUML) -------------------------------
echo "  (PlantUML no está instalado: se usan las fuentes equivalentes de docs/uml/exportacion)"
if command -v dot >/dev/null 2>&1; then
  for fuente in "$EXPORTACION"/*.dot; do
    nombre="$(basename "$fuente" .dot)"
    dot -Tsvg "$fuente" -o "$UML/$nombre.svg"
    dot -Tpng -Gdpi=110 "$fuente" -o "$UML/$nombre.png"
    echo "  ✔ $nombre (svg + png)"
  done
else
  echo "  Graphviz no está instalado; se conservan las imágenes ya generadas."
fi
if command -v python3 >/dev/null 2>&1; then
  python3 "$EXPORTACION/diagrama-secuencia.py" "$UML"
  if command -v rsvg-convert >/dev/null 2>&1; then
    rsvg-convert "$UML/diagrama-secuencia.svg" -o "$UML/diagrama-secuencia.png"
    echo "  ✔ diagrama-secuencia (png)"
  fi
fi
