@echo off
rem Detiene PostgreSQL si esta corriendo.
call "%~dp0entorno.bat" || exit /b 1

"%PG_CTL%" status -D "%DATA_DIR%" >nul 2>&1
if errorlevel 1 (
  echo [OK] PostgreSQL no estaba en ejecucion.
  exit /b 0
)

echo Deteniendo PostgreSQL...
"%PG_CTL%" stop -D "%DATA_DIR%" -m fast -w >nul 2>&1
if errorlevel 1 (
  echo [AVISO] No se pudo detener PostgreSQL de forma ordenada.
  exit /b 1
)
echo [OK] PostgreSQL detenido.
exit /b 0
