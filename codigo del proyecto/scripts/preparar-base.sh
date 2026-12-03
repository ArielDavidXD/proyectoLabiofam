#!/usr/bin/env bash
# Crea la base de datos la primera vez y aplica esquema y datos de ejemplo.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
source "$ROOT/scripts/entorno.sh" || exit 1

"$ROOT/scripts/asegurar-clases.sh" || exit 1

if [ ! -f "$DATA_DIR/PG_VERSION" ]; then
    echo
    echo "============================================"
    echo "  Primera ejecucion: preparando la base de datos"
    echo "============================================"
    echo
    if [ "$(id -u)" = "0" ]; then
        echo "[ERROR] PostgreSQL no se puede ejecutar como root."
        echo "        Ejecute el sistema con su usuario normal."
        exit 1
    fi
    rm -rf "$DATA_DIR"
    mkdir -p "$DATA_DIR"
    echo "Creando el cluster de PostgreSQL..."
    if ! "$INITDB" -D "$DATA_DIR" -U postgres -A trust -E UTF8 --locale=C > "$LOG_DIR/initdb.log" 2>&1; then
        echo "[ERROR] No fue posible crear el cluster de PostgreSQL."
        echo "        Revise el archivo $LOG_DIR/initdb.log."
        exit 1
    fi
fi

"$ROOT/scripts/iniciar-pg.sh" || exit 1

echo "Preparando el usuario, la base y los datos..."
cd "$ROOT" || exit 1
if ! LABIOFAM_PG_PORT="$PG_PORT" "$JAVA_EXE" -cp "$CP" cu.labiofam.server.tools.PrepararBase > "$LOG_DIR/base.log" 2>&1; then
    echo "[ERROR] No fue posible preparar la base de datos."
    echo "        Revise el archivo $LOG_DIR/base.log:"
    tail -n 20 "$LOG_DIR/base.log" 2>/dev/null
    exit 1
fi
echo "[OK] Base de datos preparada."
