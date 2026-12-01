@echo off
rem Starts the Banking System. Usage:  run.bat "C:\path\to\javafx-sdk\lib"
rem (or set the PATH_TO_FX environment variable once, then just run  run.bat)
setlocal
cd /d "%~dp0"
set "FX=%~1"
if "%FX%"=="" set "FX=%PATH_TO_FX%"
if "%FX%"=="" (
    echo Tell me where JavaFX is:  run.bat "C:\path\to\javafx-sdk\lib"
    exit /b 1
)

if exist out rmdir /s /q out
javac -Xlint:-deprecation --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp lib\h2.jar -sourcepath src -d out src\bank\BankingApp.java
if errorlevel 1 exit /b 1
copy /y src\bank\view\*.fxml out\bank\view\ >nul
copy /y src\bank\view\*.css out\bank\view\ >nul

java --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "out;lib\h2.jar" bank.BankingApp
