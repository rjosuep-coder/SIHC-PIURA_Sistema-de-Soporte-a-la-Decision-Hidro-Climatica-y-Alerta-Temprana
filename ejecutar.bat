@echo off
setlocal EnableExtensions
chcp 65001 >nul
cd /d "%~dp0"

set "JAVAC_EXE="
set "JAVA_EXE="

set "JAVA_HOME_LIMPIO=%JAVA_HOME%"
if not defined JAVA_HOME_LIMPIO goto buscar_en_path
if "%JAVA_HOME_LIMPIO:~-1%"=="\" set "JAVA_HOME_LIMPIO=%JAVA_HOME_LIMPIO:~0,-1%"
if exist "%JAVA_HOME_LIMPIO%\bin\javac.exe" if exist "%JAVA_HOME_LIMPIO%\bin\java.exe" (
    set "JAVAC_EXE=%JAVA_HOME_LIMPIO%\bin\javac.exe"
    set "JAVA_EXE=%JAVA_HOME_LIMPIO%\bin\java.exe"
)
:buscar_en_path

if not defined JAVAC_EXE (
    where javac.exe >nul 2>nul
    if not errorlevel 1 (
        where java.exe >nul 2>nul
        if not errorlevel 1 (
            set "JAVAC_EXE=javac"
            set "JAVA_EXE=java"
        )
    )
)

if not defined JAVAC_EXE (
    echo [ERROR] No se encontro un JDK valido ^(javac / java^).
    echo Configure la variable JAVA_HOME o agregue la carpeta bin del JDK al PATH.
    exit /b 1
)

if not exist "target\classes" mkdir "target\classes"

dir /s /b "src\main\java\*.java" > "target\sources.txt"
if errorlevel 1 (
    echo [ERROR] No se pudieron enumerar los archivos fuente en src\main\java.
    exit /b 1
)

echo [SIHC-PIURA] Compilando codigo fuente con %JAVAC_EXE%...
"%JAVAC_EXE%" -encoding UTF-8 -d target\classes @target\sources.txt
set "ERR_COMP=%errorlevel%"
if exist "target\sources.txt" del /q "target\sources.txt"

if not "%ERR_COMP%"=="0" (
    echo [ERROR] La compilacion fallo con codigo %ERR_COMP%.
    exit /b %ERR_COMP%
)

if exist "src\main\resources" (
    xcopy /E /I /Y /Q "src\main\resources\*" "target\classes\" >nul
)

echo [SIHC-PIURA] Iniciando aplicacion...
"%JAVA_EXE%" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp target\classes pe.unp.sihcpiura.AplicacionSIHCPiura %*
exit /b %errorlevel%
