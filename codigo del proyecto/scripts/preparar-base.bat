@echo off
rem Crea la base de datos del proyecto la primera vez que se ejecuta.
rem Si database\data ya existe solo comprueba el esquema y los datos.
rem No usa psql: PrepararBase.java hace el trabajo con JDBC.
call "%~dp0asegurar-clases.bat" || exit /b 1
call "%~dp0entorno.bat" || exit /b 1

if exist "%DATA_DIR%\PG_VERSION" goto :base_existente

echo.
echo ============================================
echo   Primera ejecucion: preparando la base de datos
echo ============================================
echo.

if exist "%DATA_DIR%" rmdir /s /q "%DATA_DIR%"
mkdir "%DATA_DIR%" >nul 2>&1

echo Creando el cluster de PostgreSQL...
"%INITDB%" -D "%DATA_DIR%" -U postgres -A trust -E UTF8 --locale=C > "%LOG_DIR%\initdb.log" 2>&1
if errorlevel 1 goto :error_initdb

:base_existente
call "%~dp0iniciar-pg.bat" || exit /b 1

echo Preparando el usuario, la base y los datos...
cd /d "%ROOT%"
set "LABIOFAM_PG_PORT=%PG_PORT%"
"%JAVA_EXE%" -cp "%CP%" cu.labiofam.server.tools.PrepararBase > "%LOG_DIR%\base.log" 2>&1
if errorlevel 1 goto :error_base

echo [OK] Base de datos preparada.
exit /b 0

:error_initdb
echo [ERROR] No fue posible crear el cluster de PostgreSQL.
echo         Revise el archivo "%LOG_DIR%\initdb.log".
exit /b 1

:error_base
echo [ERROR] No fue posible preparar la base de datos.
echo         Revise el archivo "%LOG_DIR%\base.log":
powershell -NoProfile -Command "Get-Content '%LOG_DIR%\base.log' -Tail 20" 2>nul
exit /b 1
