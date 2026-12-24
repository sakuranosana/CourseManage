@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"

if /i "%~1"=="test" goto test

if not defined PATH_TO_FX set "PATH_TO_FX=%~dp0lib\javafx"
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

set "FX_OPTIONS=--add-modules javafx.controls --enable-native-access=javafx.graphics,ALL-UNNAMED"
if /i "%~1"=="test-ui" goto test-ui
java --module-path "%PATH_TO_FX%" %FX_OPTIONS% -cp "out;lib/*" homework.Main
if errorlevel 1 goto failed
exit /b 0

:test-ui
javac -encoding UTF-8 --module-path "%PATH_TO_FX%" --add-modules javafx.controls -cp "out;lib/*" -d out test\homework\HomeworkActionsTest.java test\homework\HomeworkDeadlineTest.java
if errorlevel 1 exit /b 1
java --module-path "%PATH_TO_FX%" %FX_OPTIONS% -cp "out;lib/*" homework.HomeworkActionsTest
if errorlevel 1 exit /b 1
java --module-path "%PATH_TO_FX%" %FX_OPTIONS% -cp "out;lib/*" homework.HomeworkDeadlineTest
exit /b %errorlevel%

:test
javac -encoding UTF-8 -cp "lib/*" -d out src\homework\Homework.java src\homework\HomeworkDAO.java test\homework\HomeworkTest.java test\homework\HomeworkDAOTest.java
if errorlevel 1 exit /b 1
java -Dstdout.encoding=UTF-8 -cp out homework.HomeworkTest
if errorlevel 1 exit /b 1
java --enable-native-access=ALL-UNNAMED -cp "out;lib/*" homework.HomeworkDAOTest
exit /b %errorlevel%

:failed
if /i "%~1"=="test-ui" exit /b 1
pause
exit /b 1
