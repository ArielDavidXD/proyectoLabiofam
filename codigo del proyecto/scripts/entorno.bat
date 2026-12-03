@echo off
rem ============================================================
rem  LABIOFAM - Entorno comun de los scripts (Windows)
rem
rem  Detecta Java y PostgreSQL y define las rutas del proyecto.
rem  Si no estan instalados, los descarga una sola vez dentro de
rem  la carpeta .entorno\ del proyecto. No requiere permisos de
rem  administrador ni instalar nada en el sistema.
rem
rem  Se llama con CALL y NO usa SETLOCAL: las variables definidas
rem  aqui deben quedar disponibles en el script que lo llama.
rem
rem  Orden de busqueda:
rem    Java        -> runtime\ (paquete portable), .entorno\jdk,
rem                   JAVA_HOME, PATH, instalaciones habituales.
rem    PostgreSQL  -> pgsql\ (paquete portable), .entorno\pgsql,
rem                   PG_HOME, PATH, instalaciones habituales.
rem
rem  Variables que se pueden definir antes de llamar:
rem    PG_PORT    puerto de PostgreSQL   (por defecto 5433)
rem    HTTP_PORT  puerto del servidor    (por defecto 8080)
rem    LABIOFAM_MODO=build  exige un JDK con javac (para compilar)
rem    LABIOFAM_SIN_DESCARGAS=1  no descarga nada (solo avisa)
rem    LABIOFAM_SOLO_ENTORNO=1   ignora Java/PostgreSQL instalados
rem ============================================================

set "ROOT=%~dp0.."
pushd "%ROOT%" >nul 2>&1
set "ROOT=%CD%"
popd >nul 2>&1

if not defined PG_PORT set "PG_PORT=5433"
if not defined HTTP_PORT set "HTTP_PORT=8080"

set "ENTORNO_DIR=%ROOT%\.entorno"
set "DATA_DIR=%ROOT%\database\data"
set "LOG_DIR=%ROOT%\logs"
if not exist "%LOG_DIR%" mkdir "%LOG_DIR%" >nul 2>&1
set "PG_LOG=%LOG_DIR%\postgres.log"
set "SERVER_LOG=%LOG_DIR%\servidor.log"
set "SERVER_PID_FILE=%LOG_DIR%\servidor.pid"

rem ---------------- Java ----------------
set "JAVA_EXE="
set "JAVAC_EXE="
set "JAVA_OK=0"

if not defined JAVA_EXE call :PROBAR_JAVA "%ROOT%\runtime\bin\java.exe"
if not defined JAVA_EXE call :PROBAR_JAVA "%ENTORNO_DIR%\jdk\bin\java.exe"
if not defined JAVA_EXE call :PROBAR_JAVA "%ENTORNO_DIR%\jre\bin\java.exe"

if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" call :PROBAR_JAVA "%JAVA_HOME%\bin\java.exe"

if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" call :PROBAR_JAVA "C:\Program Files\Java\jdk-21\bin\java.exe"
if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" call :PROBAR_JAVA "C:\Program Files\Java\jdk-22\bin\java.exe"
if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" call :PROBAR_JAVA "C:\Program Files\Java\jdk-23\bin\java.exe"
if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" call :PROBAR_JAVA "C:\Program Files\Java\jdk-24\bin\java.exe"
if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" call :PROBAR_JAVA "C:\Program Files\Java\jdk-25\bin\java.exe"

if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" for /d %%d in ("C:\Program Files\Java\jdk*") do if not defined JAVA_EXE call :PROBAR_JAVA "%%~d\bin\java.exe"
if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" for /d %%d in ("C:\Program Files\Eclipse Adoptium\jdk*") do if not defined JAVA_EXE call :PROBAR_JAVA "%%~d\bin\java.exe"
if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" for /d %%d in ("C:\Program Files\Microsoft\jdk*") do if not defined JAVA_EXE call :PROBAR_JAVA "%%~d\bin\java.exe"
if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" for /d %%d in ("C:\Program Files\Amazon Corretto\jdk*") do if not defined JAVA_EXE call :PROBAR_JAVA "%%~d\bin\java.exe"
if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" for /d %%d in ("C:\Program Files\Zulu\zulu*") do if not defined JAVA_EXE call :PROBAR_JAVA "%%~d\bin\java.exe"

if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" for /f "delims=" %%j in ('where javac 2^>nul') do if not defined JAVA_EXE call :PROBAR_JAVA "%%~dpjjava.exe"
if not defined JAVA_EXE if not "%LABIOFAM_SOLO_ENTORNO%"=="1" for /f "delims=" %%j in ('where java 2^>nul') do if not defined JAVA_EXE call :PROBAR_JAVA "%%j"

if not defined JAVA_EXE call :DESCARGAR_JAVA
if not defined JAVA_EXE (
  echo [ERROR] No se encontro Java 21.
  if /i "%LABIOFAM_MODO%"=="build" echo         Para compilar se necesita un JDK 21 completo, con javac.
  echo         Instale Java 21 desde https://adoptium.net
  echo         o compruebe la conexion a Internet para la descarga automatica.
  exit /b 1
)

for %%i in ("%JAVA_EXE%") do set "JAVA_BIN=%%~dpi"
rem %%~dpi siempre termina en barra invertida; se quita directamente.
set "JAVA_BIN=%JAVA_BIN:~0,-1%"
set "JAVAC_EXE=%JAVA_BIN%\javac.exe"

rem ---------------- PostgreSQL ----------------
set "PG_BIN="
if exist "%ROOT%\pgsql\bin\pg_ctl.exe" set "PG_BIN=%ROOT%\pgsql\bin"
if not defined PG_BIN if exist "%ENTORNO_DIR%\pgsql\bin\pg_ctl.exe" set "PG_BIN=%ENTORNO_DIR%\pgsql\bin"
if not defined PG_BIN if not "%LABIOFAM_SOLO_ENTORNO%"=="1" if defined PG_HOME if exist "%PG_HOME%\bin\pg_ctl.exe" set "PG_BIN=%PG_HOME%\bin"
if not defined PG_BIN if not "%LABIOFAM_SOLO_ENTORNO%"=="1" for %%v in (18 17 16) do if not defined PG_BIN if exist "C:\Program Files\PostgreSQL\%%v\bin\pg_ctl.exe" set "PG_BIN=C:\Program Files\PostgreSQL\%%v\bin"
if not defined PG_BIN if not "%LABIOFAM_SOLO_ENTORNO%"=="1" for /d %%d in ("C:\Program Files\PostgreSQL\*") do if not defined PG_BIN if exist "%%~d\bin\pg_ctl.exe" set "PG_BIN=%%~d\bin"
if not defined PG_BIN if not "%LABIOFAM_SOLO_ENTORNO%"=="1" for /f "delims=" %%p in ('where pg_ctl 2^>nul') do if not defined PG_BIN for %%q in ("%%p") do set "PG_BIN=%%~dpq"
if defined PG_BIN for %%i in ("%PG_BIN%\.") do set "PG_BIN=%%~fi"

if not defined PG_BIN call :DESCARGAR_PG
if not defined PG_BIN (
  echo [ERROR] No se encontro PostgreSQL.
  echo         Instale PostgreSQL 18 desde https://www.postgresql.org/download/windows/
  echo         o compruebe la conexion a Internet para la descarga automatica.
  exit /b 1
)

set "PG_CTL=%PG_BIN%\pg_ctl.exe"
set "INITDB=%PG_BIN%\initdb.exe"

rem PostgreSQL necesita VCRUNTIME140.dll (Microsoft Visual C++). En un
rem Windows limpio puede no estar instalado; el Java incluido la trae y
rem se copia junto a postgres.exe solo si el PostgreSQL es del proyecto.
call :COPIAR_RUNTIME_PG

rem ---------------- Classpath ----------------
rem build\classes + todas las librerias de lib\*.jar
call :LABIOFAM_CLASSPATH
exit /b 0

rem ============================================================
rem  Subrutinas
rem ============================================================

:PROBAR_JAVA
rem %1 = ruta a java.exe. La usa solo si es Java 21 o superior y,
rem en modo build, si tiene javac al lado.
if defined JAVA_EXE exit /b 0
if not exist "%~1" exit /b 0
call :COMPROBAR_JAVA "%~1"
if not "%JAVA_OK%"=="1" exit /b 0
if /i "%LABIOFAM_MODO%"=="build" if not exist "%~dp1javac.exe" exit /b 0
set "JAVA_EXE=%~1"
exit /b 0

:COMPROBAR_JAVA
rem %1 = ruta a java.exe. Deja JAVA_OK=1 si la version es 21 o mayor.
set "JAVA_OK=0"
set "JAVA_VERSION="
set "JAVA_MAJOR="
set "JAVA_TMP=%TEMP%\labiofam-java-%RANDOM%.txt"
"%~1" -XshowSettings:properties -version > "%JAVA_TMP%" 2>&1
for /f "tokens=3" %%v in ('findstr /i /c:"java.version =" "%JAVA_TMP%"') do if not defined JAVA_VERSION set "JAVA_VERSION=%%v"
del /q "%JAVA_TMP%" >nul 2>&1
if not defined JAVA_VERSION exit /b 0
for /f "delims=.-_+ " %%m in ("%JAVA_VERSION%") do set "JAVA_MAJOR=%%m"
if not defined JAVA_MAJOR exit /b 0
if %JAVA_MAJOR% GEQ 21 set "JAVA_OK=1"
exit /b 0

:DESCARGAR_JAVA
if "%LABIOFAM_SIN_DESCARGAS%"=="1" exit /b 0
if /i "%LABIOFAM_MODO%"=="build" (
  call :DESCARGAR_JAVA_ZIP "https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse" "jdk"
) else (
  call :DESCARGAR_JAVA_ZIP "https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jre/hotspot/normal/eclipse" "jre"
)
exit /b 0

:DESCARGAR_JAVA_ZIP
rem %1 = URL, %2 = carpeta destino (jre o jdk)
echo.
echo [INFO] Java 21 no esta instalado. Descargando Java 21...
if /i "%~2"=="jdk" echo        JDK completo, unos 196 MB, solo la primera vez.
if /i "%~2"=="jre" echo        JRE, unos 47 MB, solo la primera vez.
if not exist "%ENTORNO_DIR%" mkdir "%ENTORNO_DIR%" >nul 2>&1
set "JAVA_ZIP=%ENTORNO_DIR%\%~2.zip"
call :DESCARGAR "%~1" "%JAVA_ZIP%"
if errorlevel 1 (
  echo [ERROR] No fue posible descargar Java.
  exit /b 0
)
echo [INFO] Extrayendo Java...
if exist "%ENTORNO_DIR%\%~2" rmdir /s /q "%ENTORNO_DIR%\%~2" >nul 2>&1
if exist "%ENTORNO_DIR%\%~2-tmp" rmdir /s /q "%ENTORNO_DIR%\%~2-tmp" >nul 2>&1
mkdir "%ENTORNO_DIR%\%~2-tmp" >nul 2>&1
tar -xf "%JAVA_ZIP%" -C "%ENTORNO_DIR%\%~2-tmp"
if errorlevel 1 (
  echo [ERROR] No fue posible extraer Java.
  del /q "%JAVA_ZIP%" >nul 2>&1
  exit /b 0
)
for /d %%d in ("%ENTORNO_DIR%\%~2-tmp\*") do move "%%~fd" "%ENTORNO_DIR%\%~2" >nul 2>&1
rmdir /s /q "%ENTORNO_DIR%\%~2-tmp" >nul 2>&1
del /q "%JAVA_ZIP%" >nul 2>&1
if exist "%ENTORNO_DIR%\%~2\bin\java.exe" (
  set "JAVA_EXE=%ENTORNO_DIR%\%~2\bin\java.exe"
  echo [OK] Java 21 instalado en .entorno\%~2
)
exit /b 0

:DESCARGAR_PG
if "%LABIOFAM_SIN_DESCARGAS%"=="1" exit /b 0
echo.
echo [INFO] PostgreSQL no esta instalado. Descargando PostgreSQL 18...
echo        Son unos 24 MB y solo se descarga la primera vez.
if not exist "%ENTORNO_DIR%" mkdir "%ENTORNO_DIR%" >nul 2>&1
set "PG_JAR=%ENTORNO_DIR%\pgsql.jar"
call :DESCARGAR "https://repo1.maven.org/maven2/io/zonky/test/postgres/embedded-postgres-binaries-windows-amd64/18.1.0/embedded-postgres-binaries-windows-amd64-18.1.0.jar" "%PG_JAR%"
if errorlevel 1 (
  echo [ERROR] No fue posible descargar PostgreSQL.
  exit /b 0
)
echo [INFO] Extrayendo PostgreSQL...
if exist "%ENTORNO_DIR%\pgsql" rmdir /s /q "%ENTORNO_DIR%\pgsql" >nul 2>&1
mkdir "%ENTORNO_DIR%\pgsql" >nul 2>&1
tar -xf "%PG_JAR%" -C "%ENTORNO_DIR%" postgres-windows-x86_64.txz
if errorlevel 1 (
  echo [ERROR] No fue posible extraer PostgreSQL.
  del /q "%PG_JAR%" >nul 2>&1
  exit /b 0
)
tar -xJf "%ENTORNO_DIR%\postgres-windows-x86_64.txz" -C "%ENTORNO_DIR%\pgsql"
if errorlevel 1 (
  echo [ERROR] No fue posible descomprimir PostgreSQL.
  del /q "%PG_JAR%" >nul 2>&1
  del /q "%ENTORNO_DIR%\postgres-windows-x86_64.txz" >nul 2>&1
  exit /b 0
)
del /q "%ENTORNO_DIR%\postgres-windows-x86_64.txz" >nul 2>&1
del /q "%PG_JAR%" >nul 2>&1
if exist "%ENTORNO_DIR%\pgsql\bin\pg_ctl.exe" (
  set "PG_BIN=%ENTORNO_DIR%\pgsql\bin"
  echo [OK] PostgreSQL 18 instalado en .entorno\pgsql
)
exit /b 0

:DESCARGAR
rem %1 = URL, %2 = archivo destino. Usa curl y si falla PowerShell.
where curl.exe >nul 2>&1
if not errorlevel 1 (
  curl.exe -L --fail --retry 3 --connect-timeout 20 -o "%~2" "%~1"
  if not errorlevel 1 exit /b 0
  echo [AVISO] La descarga con curl fallo; intentando con PowerShell...
)
powershell -NoProfile -ExecutionPolicy Bypass -Command "try { $ProgressPreference='SilentlyContinue'; Invoke-WebRequest -Uri '%~1' -OutFile '%~2' -UseBasicParsing -TimeoutSec 900; exit 0 } catch { Write-Host ('[ERROR] ' + $_.Exception.Message); exit 1 }"
exit /b %errorlevel%

:LABIOFAM_CLASSPATH
setlocal EnableDelayedExpansion
set "CP=%ROOT%\build\classes"
if not exist "%ROOT%\build\classes\cu\labiofam\server\app\ServerMain.class" if exist "%ROOT%\lib\labiofam.jar" set "CP=%ROOT%\lib\labiofam.jar"
for %%j in ("%ROOT%\lib\*.jar") do if /i not "%%~nxj"=="labiofam.jar" set "CP=!CP!;%%~fj"
endlocal & set "CP=%CP%"
exit /b 0

:COPIAR_RUNTIME_PG
rem Copia el runtime de Visual C++ que necesita PostgreSQL cuando la
rem carpeta pgsql es del proyecto (paquete portable o .entorno). No toca
rem una instalacion normal de PostgreSQL en Archivos de programa.
if /i not "%PG_BIN%"=="%ENTORNO_DIR%\pgsql\bin" if /i not "%PG_BIN%"=="%ROOT%\pgsql\bin" exit /b 0
if not exist "%PG_BIN%\postgres.exe" exit /b 0
if not exist "%JAVA_BIN%\vcruntime140.dll" exit /b 0
if not exist "%PG_BIN%\vcruntime140.dll" copy /Y "%JAVA_BIN%\vcruntime140.dll" "%PG_BIN%\" >nul 2>&1
if exist "%JAVA_BIN%\vcruntime140_1.dll" if not exist "%PG_BIN%\vcruntime140_1.dll" copy /Y "%JAVA_BIN%\vcruntime140_1.dll" "%PG_BIN%\" >nul 2>&1
if exist "%JAVA_BIN%\msvcp140.dll" if not exist "%PG_BIN%\msvcp140.dll" copy /Y "%JAVA_BIN%\msvcp140.dll" "%PG_BIN%\" >nul 2>&1
exit /b 0
