#!/usr/bin/env bash
# Prepara e inicia la base de datos.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec "$ROOT/scripts/preparar-base.sh"
