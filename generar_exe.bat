@echo off
setlocal EnableExtensions
chcp 65001 >nul
cd /d "%~dp0"

set "JDK_BIN="
set "JAVAC_EXE="
set "JAR_EXE="
set "JPACKAGE_EXE="

set "JAVA_HOME_LIMPIO=%JAVA_HOME%"
if not defined JAVA_HOME_LIMPIO goto buscar_en_path
if "%JAVA_HOME_LIMPIO:~-1%"=="\" set "JAVA_HOME_LIMPIO=%JAVA_HOME_LIMPIO:~0,-1%"
if exist "%JAVA_HOME_LIMPIO%\bin\javac.exe" if exist "%JAVA_HOME_LIMPIO%\bin\jar.exe" if exist "%JAVA_HOME_LIMPIO%\bin\jpackage.exe" (
    set "JDK_BIN=%JAVA_HOME_LIMPIO%\bin"
    set "JAVAC_EXE=%JDK_BIN%\javac.exe"
    set "JAR_EXE=%JDK_BIN%\jar.exe"
    set "JPACKAGE_EXE=%JDK_BIN%\jpackage.exe"
)

:buscar_en_path
if not defined JAVAC_EXE (
    where javac.exe >nul 2>nul
    if not errorlevel 1 (
        where jar.exe >nul 2>nul
        if not errorlevel 1 (
            where jpackage.exe >nul 2>nul
            if not errorlevel 1 (
                set "JAVAC_EXE=javac"
                set "JAR_EXE=jar"
                set "JPACKAGE_EXE=jpackage"
            )
        )
    )
)

if not defined JAVAC_EXE (
    echo [ERROR] No se encontro un JDK 21+/25 valido con javac, jar y jpackage.
    echo Configure JAVA_HOME o agregue la carpeta bin del JDK al PATH.
    exit /b 1
)

echo [1/5] Limpiando y compilando codigo fuente con -Xlint:all -Werror...
if exist "target\classes" rmdir /s /q "target\classes"
if exist "target\jpackage-input" rmdir /s /q "target\jpackage-input"
if exist "target\SIHC-PIURA.jar" del /q "target\SIHC-PIURA.jar"
mkdir "target\classes"
mkdir "target\jpackage-input"

dir /s /b "src\main\java\*.java" > "target\sources.txt"
if errorlevel 1 (
    echo [ERROR] No se pudieron enumerar los archivos fuente en src\main\java.
    exit /b 1
)

"%JAVAC_EXE%" -encoding UTF-8 -Xlint:all -Werror -d target\classes @target\sources.txt
set "ERR_COMP=%errorlevel%"
if exist "target\sources.txt" del /q "target\sources.txt"
if not "%ERR_COMP%"=="0" (
    echo [ERROR] La compilacion fallo con codigo %ERR_COMP%.
    exit /b %ERR_COMP%
)

if exist "src\main\resources" (
    xcopy /E /I /Y /Q "src\main\resources\*" "target\classes\" >nul
)

echo [2/5] Empaquetando target\SIHC-PIURA.jar...
"%JAR_EXE%" --create --file "target\SIHC-PIURA.jar" --main-class pe.unp.sihcpiura.AplicacionSIHCPiura -C target\classes .
if errorlevel 1 (
    echo [ERROR] No se pudo generar target\SIHC-PIURA.jar.
    exit /b 1
)
copy /y "target\SIHC-PIURA.jar" "target\jpackage-input\SIHC-PIURA.jar" >nul

echo [3/5] Generando ejecutable portable Windows mediante jpackage...
if exist "dist\SIHC-PIURA" rmdir /s /q "dist\SIHC-PIURA"
if not exist "dist" mkdir "dist"

"%JPACKAGE_EXE%" ^
  --type app-image ^
  --name "SIHC-PIURA" ^
  --app-version "1.0.0" ^
  --vendor "Ricardo Pingo - UNP" ^
  --description "Sistema de Soporte a la Decision Hidro-Climatica y Alerta Temprana - Region Piura" ^
  --input target\jpackage-input ^
  --main-jar SIHC-PIURA.jar ^
  --main-class pe.unp.sihcpiura.AplicacionSIHCPiura ^
  --dest dist ^
  --icon src\main\resources\icono_sihc.ico ^
  --add-modules "java.base,java.desktop,java.net.http,jdk.crypto.ec" ^
  --java-options "-Dfile.encoding=UTF-8"

if errorlevel 1 (
    echo [ERROR] jpackage fallo al construir dist\SIHC-PIURA\SIHC-PIURA.exe.
    exit /b 1
)

echo [4/5] Copiando CSV de muestra en dist\SIHC-PIURA\datos...
if exist "datos\muestra_estacion_importacion.csv" (
    if not exist "dist\SIHC-PIURA\datos" mkdir "dist\SIHC-PIURA\datos"
    copy /y "datos\muestra_estacion_importacion.csv" "dist\SIHC-PIURA\datos\muestra_estacion_importacion.csv" >nul
)

echo [5/5] Generando instalador Windows mediante Inno Setup (si esta disponible)...
set "ISCC_EXE="
if exist "%LOCALAPPDATA%\Programs\Inno Setup 6\ISCC.exe" set "ISCC_EXE=%LOCALAPPDATA%\Programs\Inno Setup 6\ISCC.exe"
if not defined ISCC_EXE if exist "C:\Program Files (x86)\Inno Setup 6\ISCC.exe" set "ISCC_EXE=C:\Program Files (x86)\Inno Setup 6\ISCC.exe"
if not defined ISCC_EXE if exist "C:\Program Files\Inno Setup 6\ISCC.exe" set "ISCC_EXE=C:\Program Files\Inno Setup 6\ISCC.exe"
if not defined ISCC_EXE (
    where iscc.exe >nul 2>nul
    if not errorlevel 1 set "ISCC_EXE=iscc.exe"
)

if not defined ISCC_EXE goto omitir_instalador
if not exist "instalador_sihc_piura.iss" goto omitir_instalador
"%ISCC_EXE%" "instalador_sihc_piura.iss"
if errorlevel 1 (
    echo [ERROR] Inno Setup fallo al generar dist\SIHC-PIURA-1.0.0-Setup.exe.
    exit /b 1
)
echo [OK] Instalador Windows generado exitosamente en:
echo      dist\SIHC-PIURA-1.0.0-Setup.exe
goto fin_distribucion

:omitir_instalador
echo [AVISO] Inno Setup ^(ISCC.exe^) no encontrado; se omitio el instalador Setup.exe.

:fin_distribucion

echo.
echo [OK] Distribucion portable generada exitosamente en:
echo      dist\SIHC-PIURA\SIHC-PIURA.exe
exit /b 0
