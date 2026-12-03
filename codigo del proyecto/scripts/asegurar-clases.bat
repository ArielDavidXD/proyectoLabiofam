@echo off
rem Compila las clases si todavia no existen.
rem No define las variables de entorno: el script que lo llama debe
rem ejecutar entorno.bat despues (asi se descarga un JRE solo si hace falta).
set "ROOT=%~dp0.."
pushd "%ROOT%" >nul 2>&1
set "ROOT=%CD%"
popd >nul 2>&1

if exist "%ROOT%\build\classes\cu\labiofam\server\app\ServerMain.class" exit /b 0
if exist "%ROOT%\lib\labiofam.jar" exit /b 0

if not exist "%~dp0compilar.bat" (
  echo [ERROR] Faltan las clases compiladas del programa.
  exit /b 1
)

echo Compilando el proyecto por primera vez...
call "%~dp0compilar.bat"
exit /b %errorlevel%
