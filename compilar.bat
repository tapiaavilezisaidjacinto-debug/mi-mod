@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (
  echo FALLO la compilacion. Manda una foto de esta ventana.
) else (
  echo LISTO. El .jar esta en la carpeta build\libs
  explorer build\libs
)
pause
