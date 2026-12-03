@echo off
setlocal EnableExtensions
chcp 65001 >nul
title LABIOFAM - Detener
cd /d "%~dp0"

call "%~dp0scripts\entorno.bat"
if errorlevel 1 goto :fin

call "%~dp0scripts\detener-servidor.bat"
call "%~dp0scripts\detener-pg.bat"

echo.
echo [OK] Sistema detenido.

:fin
echo.
pause
