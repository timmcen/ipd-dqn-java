@echo off
setlocal
cd /d "%~dp0"

set "JAVAC_CMD="
set "JAVA_CMD="

where javac >nul 2>nul
if %errorlevel%==0 (
    set "JAVAC_CMD=javac"
    set "JAVA_CMD=java"
)

if not defined JAVAC_CMD if defined JAVA_HOME (
    if exist "%JAVA_HOME%\bin\javac.exe" (
        set "JAVAC_CMD=%JAVA_HOME%\bin\javac.exe"
        set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
    )
)

if not defined JAVAC_CMD (
    for %%R in ("%USERPROFILE%\.jdks" "C:\Program Files\Java" "C:\Program Files\Eclipse Adoptium" "C:\Program Files\Microsoft" "C:\Program Files\BellSoft" "C:\Program Files\Zulu") do (
        if exist "%%~R" (
            for /d %%D in ("%%~R\*") do (
                if not defined JAVAC_CMD if exist "%%~D\bin\javac.exe" (
                    set "JAVAC_CMD=%%~D\bin\javac.exe"
                    set "JAVA_CMD=%%~D\bin\java.exe"
                )
            )
        )
    )
)

if not defined JAVAC_CMD (
    echo [ERROR] JDK 21+ not found. Please install JDK 21+ or add JDK\bin to PATH.
    pause
    exit /b 1
)

if not exist bin mkdir bin
"%JAVAC_CMD%" -encoding UTF-8 -d bin src\main\java\ru\kubsu\gametheory\*.java
if %errorlevel% neq 0 (
    echo [ERROR] Compilation failed. Make sure JDK 21+ is installed.
    pause
    exit /b %errorlevel%
)

chcp 65001 > nul
"%JAVA_CMD%" -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp bin ru.kubsu.gametheory.Main %*
if %errorlevel% neq 0 pause
if /i "%~1"=="--cli" pause
