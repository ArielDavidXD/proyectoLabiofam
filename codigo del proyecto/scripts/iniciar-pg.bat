@echo off
rem Inicia PostgreSQL con la base del proyecto si todavia no esta corriendo.
call "%~dp0entorno.bat" || exit /b 1

"%PG_CTL%" status -D "%DATA_DIR%" >nul 2>&1
if not errorlevel 1 (
  echo [OK] PostgreSQL ya esta corriendo en el puerto %PG_PORT%.
  exit /b 0
)

echo Iniciando PostgreSQL en el puerto %PG_PORT%...
"%PG_CTL%" start -D "%DATA_DIR%" -o "-p %PG_PORT%" -l "%PG_LOG%" -w
if errorlevel 1 (
  echo [ERROR] No fue posible iniciar PostgreSQL.
  echo         Revise el archivo "%PG_LOG%".
  echo         Si el puerto %PG_PORT% esta ocupado, cierre el otro PostgreSQL.
  exit /b 1
)
echo [OK] PostgreSQL iniciado.
exit /b 0
