#!/usr/bin/env bash
# ============================================================
#  LABIOFAM - Entorno comun de los scripts (Linux)
#
#  Detecta Java y PostgreSQL. Si no estan instalados, los
#  descarga una sola vez dentro de .entorno/ del proyecto.
#  No requiere permisos de administrador.
#
#  Se carga con:  source scripts/entorno.sh
#
#  Variables opcionales:
#    PG_PORT=5433
#    HTTP_PORT=8080
#    LABIOFAM_MODO=build        exige un JDK con javac
#    LABIOFAM_SIN_DESCARGAS=1   no descarga nada
#    LABIOFAM_SOLO_ENTORNO=1    ignora Java/PostgreSQL instalados
# ============================================================

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENTORNO_DIR="$ROOT/.entorno"
DATA_DIR="$ROOT/database/data"
LOG_DIR="$ROOT/logs"
mkdir -p "$LOG_DIR" 2>/dev/null

PG_LOG="$LOG_DIR/postgres.log"
SERVER_LOG="$LOG_DIR/servidor.log"
SERVER_PID_FILE="$LOG_DIR/servidor.pid"
PG_PORT="${PG_PORT:-5433}"
HTTP_PORT="${HTTP_PORT:-8080}"
export PG_PORT HTTP_PORT

descargar() {
    local url="$1" destino="$2"
    if command -v curl >/dev/null 2>&1; then
        curl -fL --retry 3 --connect-timeout 20 -o "$destino" "$url"
    elif command -v wget >/dev/null 2>&1; then
        wget -O "$destino" "$url"
    else
        echo "[ERROR] Se necesita curl o wget para la descarga automatica." >&2
        return 1
    fi
}

java_ok() {
    local exe="$1" version major
    [ -x "$exe" ] || return 1
    version="$("$exe" -version 2>&1 | awk -F'"' '/version/ {print $2; exit}')"
    [ -n "$version" ] || return 1
    major="${version%%.*}"
    major="${major%%-*}"
    case "$major" in
        ''|*[!0-9]*) return 1 ;;
    esac
    [ "$major" -ge 21 ] || return 1
    if [ "${LABIOFAM_MODO:-run}" = "build" ] && [ ! -x "$(dirname "$exe")/javac" ]; then
        return 1
    fi
    return 0
}

descargar_java() {
    local tipo="jre" url arch tmp dir
    if [ "${LABIOFAM_MODO:-run}" = "build" ]; then tipo="jdk"; fi
    echo "[INFO] Java 21 no esta instalado. Descargando Java 21..."
    if [ "$tipo" = "jdk" ]; then
        echo "       JDK completo, unos 200 MB, solo la primera vez."
    else
        echo "       JRE, unos 50 MB, solo la primera vez."
    fi
    mkdir -p "$ENTORNO_DIR" || return 1
    arch="$(uname -m)"
    case "$arch" in
        x86_64|amd64) url="https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/$tipo/hotspot/normal/eclipse" ;;
        aarch64|arm64) url="https://api.adoptium.net/v3/binary/latest/21/ga/linux/aarch64/$tipo/hotspot/normal/eclipse" ;;
        *) echo "[ERROR] Arquitectura no soportada: $arch" >&2; return 1 ;;
    esac
    tmp="$ENTORNO_DIR/$tipo.tar.gz"
    descargar "$url" "$tmp" || return 1
    echo "[INFO] Extrayendo Java..."
    rm -rf "$ENTORNO_DIR/$tipo" "$ENTORNO_DIR/$tipo-tmp"
    mkdir -p "$ENTORNO_DIR/$tipo-tmp" || return 1
    if ! tar -xzf "$tmp" -C "$ENTORNO_DIR/$tipo-tmp"; then
        rm -f "$tmp"
        return 1
    fi
    dir="$(find "$ENTORNO_DIR/$tipo-tmp" -mindepth 1 -maxdepth 1 -type d | head -n 1)"
    if [ -z "$dir" ] || ! mv "$dir" "$ENTORNO_DIR/$tipo"; then
        rm -rf "$ENTORNO_DIR/$tipo-tmp"
        rm -f "$tmp"
        return 1
    fi
    rm -rf "$ENTORNO_DIR/$tipo-tmp"
    rm -f "$tmp"
    JAVA_EXE="$ENTORNO_DIR/$tipo/bin/java"
    if ! java_ok "$JAVA_EXE"; then
        echo "[ERROR] El Java descargado no funciona en este sistema." >&2
        return 1
    fi
    echo "[OK] Java 21 instalado en .entorno/$tipo"
    return 0
}

detectar_java() {
    local candidato
    JAVA_EXE=""
    for candidato in "$ROOT/runtime/bin/java" "$ENTORNO_DIR/jdk/bin/java" "$ENTORNO_DIR/jre/bin/java"; do
        if java_ok "$candidato"; then JAVA_EXE="$candidato"; break; fi
    done
    if [ -z "$JAVA_EXE" ] && [ "${LABIOFAM_SOLO_ENTORNO:-0}" != "1" ] && [ -n "${JAVA_HOME:-}" ]; then
        if java_ok "$JAVA_HOME/bin/java"; then JAVA_EXE="$JAVA_HOME/bin/java"; fi
    fi
    if [ -z "$JAVA_EXE" ] && [ "${LABIOFAM_SOLO_ENTORNO:-0}" != "1" ] && command -v javac >/dev/null 2>&1; then
        candidato="$(dirname "$(readlink -f "$(command -v javac)")")/java"
        if java_ok "$candidato"; then JAVA_EXE="$candidato"; fi
    fi
    if [ -z "$JAVA_EXE" ] && [ "${LABIOFAM_SOLO_ENTORNO:-0}" != "1" ] && command -v java >/dev/null 2>&1; then
        candidato="$(readlink -f "$(command -v java)")"
        if java_ok "$candidato"; then JAVA_EXE="$candidato"; fi
    fi
    if [ -z "$JAVA_EXE" ]; then
        if [ "${LABIOFAM_SIN_DESCARGAS:-0}" = "1" ]; then return 1; fi
        descargar_java || return 1
    fi
    return 0
}

descargar_pg() {
    echo "[INFO] PostgreSQL no esta instalado. Descargando PostgreSQL 18..."
    echo "       Son unos 15 MB y solo se descarga la primera vez."
    mkdir -p "$ENTORNO_DIR" || return 1
    local arch artifact txz url jar
    arch="$(uname -m)"
    case "$arch" in
        x86_64|amd64) artifact="embedded-postgres-binaries-linux-amd64"; txz="postgres-linux-x86_64.txz" ;;
        aarch64|arm64) artifact="embedded-postgres-binaries-linux-arm64v8"; txz="postgres-linux-arm_64.txz" ;;
        *) echo "[ERROR] Arquitectura no soportada: $arch" >&2; return 1 ;;
    esac
    url="https://repo1.maven.org/maven2/io/zonky/test/postgres/$artifact/18.1.0/$artifact-18.1.0.jar"
    jar="$ENTORNO_DIR/pgsql.jar"
    descargar "$url" "$jar" || return 1
    echo "[INFO] Extrayendo PostgreSQL..."
    rm -rf "$ENTORNO_DIR/pgsql"
    mkdir -p "$ENTORNO_DIR/pgsql" || return 1
    if ! tar -xf "$jar" -C "$ENTORNO_DIR" "$txz"; then
        rm -f "$jar"
        return 1
    fi
    if tar -xJf "$ENTORNO_DIR/$txz" -C "$ENTORNO_DIR/pgsql" 2>/dev/null; then
        :
    elif command -v xz >/dev/null 2>&1; then
        if ! xz -dc "$ENTORNO_DIR/$txz" | tar -xf - -C "$ENTORNO_DIR/pgsql"; then
            rm -f "$jar" "$ENTORNO_DIR/$txz"
            return 1
        fi
    else
        echo "[ERROR] Se necesita tar con soporte xz o el programa xz." >&2
        rm -f "$jar" "$ENTORNO_DIR/$txz"
        return 1
    fi
    rm -f "$jar" "$ENTORNO_DIR/$txz"
    PG_BIN="$ENTORNO_DIR/pgsql/bin"
    if [ ! -x "$PG_BIN/pg_ctl" ]; then
        echo "[ERROR] El PostgreSQL descargado no funciona en este sistema." >&2
        return 1
    fi
    echo "[OK] PostgreSQL 18 instalado en .entorno/pgsql"
    return 0
}

detectar_pg() {
    local candidato
    PG_BIN=""
    for candidato in "$ROOT/pgsql/bin" "$ENTORNO_DIR/pgsql/bin"; do
        if [ -x "$candidato/pg_ctl" ]; then PG_BIN="$candidato"; break; fi
    done
    if [ -z "$PG_BIN" ] && [ "${LABIOFAM_SOLO_ENTORNO:-0}" != "1" ] && [ -n "${PG_HOME:-}" ] && [ -x "$PG_HOME/bin/pg_ctl" ]; then
        PG_BIN="$PG_HOME/bin"
    fi
    if [ -z "$PG_BIN" ] && [ "${LABIOFAM_SOLO_ENTORNO:-0}" != "1" ] && command -v pg_ctl >/dev/null 2>&1; then
        PG_BIN="$(dirname "$(readlink -f "$(command -v pg_ctl)")")"
    fi
    if [ -z "$PG_BIN" ]; then
        if [ "${LABIOFAM_SIN_DESCARGAS:-0}" = "1" ]; then return 1; fi
        descargar_pg || return 1
    fi
    return 0
}

detectar_java || { echo "[ERROR] No se encontro Java 21." >&2; return 1; }
detectar_pg || { echo "[ERROR] No se encontro PostgreSQL." >&2; return 1; }

JAVA_BIN="$(dirname "$JAVA_EXE")"
JAVAC_EXE="$JAVA_BIN/javac"
PG_CTL="$PG_BIN/pg_ctl"
INITDB="$PG_BIN/initdb"

# Las bibliotecas de PostgreSQL descargado estan en lib/ junto a bin/.
export LD_LIBRARY_PATH="$PG_BIN/../lib${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"

CP="$ROOT/build/classes"
if [ ! -f "$ROOT/build/classes/cu/labiofam/server/app/ServerMain.class" ] && [ -f "$ROOT/lib/labiofam.jar" ]; then
    CP="$ROOT/lib/labiofam.jar"
fi
for jar in "$ROOT"/lib/*.jar; do
    [ -f "$jar" ] || continue
    [ "$jar" = "$ROOT/lib/labiofam.jar" ] && continue
    CP="$CP:$jar"
done

export JAVA_EXE JAVAC_EXE PG_BIN PG_CTL INITDB CP
export LABIOFAM_DB_URL="${LABIOFAM_DB_URL:-jdbc:postgresql://127.0.0.1:$PG_PORT/labiofam}"
export LABIOFAM_PORT="${LABIOFAM_PORT:-$HTTP_PORT}"
return 0
