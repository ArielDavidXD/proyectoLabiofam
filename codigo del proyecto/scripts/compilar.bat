@echo off
rem Compila shared, server y client en build\classes.
rem Lo llama compilar.bat y empaquetar-distribucion.bat.
rem LABIOFAM_MODO=build obliga a usar un JDK con javac; si solo hay un
rem JRE, entorno.bat descarga Java 21 automaticamente.
set "LABIOFAM_MODO=build"
call "%~dp0entorno.bat" || exit /b 1

if not exist "%JAVAC_EXE%" (
  echo [ERROR] No se encontro javac.
  echo         Para compilar se necesita un JDK 21 o superior, no solo un JRE.
  exit /b 1
)

cd /d "%ROOT%"
if exist build\classes rmdir /s /q build\classes
mkdir build\classes >nul 2>&1

setlocal EnableDelayedExpansion

set "FILES="
for /R shared\src\main\java %%f in (*.java) do set "FILES=!FILES! "%%f""
"%JAVAC_EXE%" -encoding UTF-8 -cp "%CP%" -d build\classes !FILES!
if errorlevel 1 goto :error

set "FILES="
for /R server\src\main\java %%f in (*.java) do set "FILES=!FILES! "%%f""
"%JAVAC_EXE%" -encoding UTF-8 -cp "%CP%" -d build\classes !FILES!
if errorlevel 1 goto :error

set "FILES="
for /R client\src\main\java %%f in (*.java) do set "FILES=!FILES! "%%f""
"%JAVAC_EXE%" -encoding UTF-8 -cp "%CP%" -d build\classes !FILES!
if errorlevel 1 goto :error

endlocal
if exist "%JAVA_BIN%\jar.exe" (
  "%JAVA_BIN%\jar.exe" --create --file "%ROOT%\lib\labiofam.jar" -C "%ROOT%\build\classes" .
  if errorlevel 1 echo [AVISO] No fue posible actualizar lib\labiofam.jar.
) else (
  echo [AVISO] No se encontro jar.exe; lib\labiofam.jar no se actualizo.
)
echo [OK] Compilacion completada sin errores.
exit /b 0

:error
endlocal
echo [ERROR] La compilacion fallo.
exit /b 1
