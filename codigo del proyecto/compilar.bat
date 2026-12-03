@echo off
chcp 65001 >nul
title Compilar LABIOFAM
echo Recompilando proyecto LABIOFAM...
echo.

call "%~dp0scripts\compilar.bat"
if errorlevel 1 (
  echo.
  echo [ERROR] La compilacion fallo. Revise los mensajes anteriores.
) else (
  echo.
  echo [OK] Compilacion completada sin errores.
)

echo.
pause
