@echo off
set "D=%LOCALAPPDATA%\katana-mod"
set "M=%APPDATA%\.minecraft\mods"
if not exist "%D%" mkdir "%D%"
echo Descargando la ultima version...
curl -f -L -o "%D%\main.zip" https://github.com/tapiaavilezisaidjacinto-debug/mi-mod/archive/refs/heads/main.zip
if errorlevel 1 goto fallo
if exist "%D%\mi-mod-main" rmdir /s /q "%D%\mi-mod-main"
tar -xf "%D%\main.zip" -C "%D%"
if errorlevel 1 goto fallo
cd /d "%D%\mi-mod-main"
if errorlevel 1 goto fallo
echo Compilando...
call gradlew.bat build -q
if errorlevel 1 goto fallo
if not exist "%M%" mkdir "%M%"
del /q "%M%\katana-mod-*.jar" 2>nul
copy /y "build\libs\katana-mod-*.jar" "%M%"
if errorlevel 1 goto fallo
echo.
echo LISTO. Mod actualizado. Ya puedes abrir Minecraft.
pause
exit /b 0
:fallo
echo.
echo FALLO. Cierra Minecraft y prueba otra vez. Si sigue, manda una foto.
pause
exit /b 1
