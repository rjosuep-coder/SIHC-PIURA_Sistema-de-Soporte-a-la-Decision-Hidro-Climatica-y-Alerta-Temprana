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

echo [1/4] Limpiando y compilando codigo fuente con -Xlint:all -Werror...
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

echo [2/4] Empaquetando target\SIHC-PIURA.jar...
"%JAR_EXE%" --create --file "target\SIHC-PIURA.jar" --main-class pe.unp.sihcpiura.AplicacionSIHCPiura -C target\classes .
if errorlevel 1 (
    echo [ERROR] No se pudo generar target\SIHC-PIURA.jar.
    exit /b 1
)
copy /y "target\SIHC-PIURA.jar" "target\jpackage-input\SIHC-PIURA.jar" >nul

echo [3/4] Generando ejecutable portable Windows mediante jpackage...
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

echo [4/4] Copiando CSV de muestra en dist\SIHC-PIURA\datos...
if exist "datos\muestra_estacion_importacion.csv" (
    if not exist "dist\SIHC-PIURA\datos" mkdir "dist\SIHC-PIURA\datos"
    copy /y "datos\muestra_estacion_importacion.csv" "dist\SIHC-PIURA\datos\muestra_estacion_importacion.csv" >nul
)

echo.
echo [OK] Distribucion portable generada exitosamente en:
echo      dist\SIHC-PIURA\SIHC-PIURA.exe
exit /b 0
