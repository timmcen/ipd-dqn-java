@echo off
chcp 65001 > nul
if not exist bin mkdir bin
javac -encoding UTF-8 -d bin src\main\java\ru\kubsu\gametheory\*.java
if %errorlevel% neq 0 (
    echo Ошибка компиляции. Убедитесь, что установлен JDK 21+.
    pause
    exit /b %errorlevel%
)
java -Dfile.encoding=UTF-8 -cp bin ru.kubsu.gametheory.Main
pause
