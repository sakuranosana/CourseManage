@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"

if /i "%~1"=="test" goto test

if not exist "%PATH_TO_FX%\javafx.controls.jar" (
    echo 请将 PATH_TO_FX 设置为 JavaFX SDK 的 lib 目录。
    goto failed
)
if not exist "lib\sqlite-jdbc-*.jar" (
    echo 请将 SQLite JDBC 驱动放入项目的 lib 目录。
    goto failed
)

javac -encoding UTF-8 --module-path "%PATH_TO_FX%" --add-modules javafx.controls -cp "lib/*" -d out src\homework\*.java
if errorlevel 1 goto failed
copy /y "src\homework\main.css" "out\homework\main.css" >nul
if errorlevel 1 goto failed

java --module-path "%PATH_TO_FX%" --add-modules javafx.controls --enable-native-access=javafx.graphics -cp "out;lib/*" homework.Main
if errorlevel 1 goto failed
exit /b 0

:test
javac -encoding UTF-8 -d out src\homework\Homework.java test\homework\HomeworkTest.java
if errorlevel 1 exit /b 1
java -Dstdout.encoding=UTF-8 -cp out homework.HomeworkTest
exit /b %errorlevel%

:failed
pause
exit /b 1
