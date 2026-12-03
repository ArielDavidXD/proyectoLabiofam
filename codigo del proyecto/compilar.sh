#!/usr/bin/env bash
# Recompila el proyecto.
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
exec "$ROOT/scripts/compilar.sh"
