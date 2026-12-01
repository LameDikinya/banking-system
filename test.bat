@echo off
rem Runs every test suite. Usage:  test.bat "C:\path\to\javafx-sdk\lib"
rem To save the results:           test.bat "C:\path\to\javafx-sdk\lib" > docs\test-results.txt 2>&1
setlocal
cd /d "%~dp0"
set "FX=%~1"
if "%FX%"=="" set "FX=%PATH_TO_FX%"
if "%FX%"=="" (
    echo Tell me where JavaFX is:  test.bat "C:\path\to\javafx-sdk\lib"
    exit /b 1
)

if exist out rmdir /s /q out
javac -Xlint:-deprecation --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp lib\h2.jar -sourcepath src -d out src\bank\BankingApp.java src\bank\model\BankingTests.java src\bank\persistence\DaoTests.java src\bank\controller\ControllerTests.java src\bank\integration\IntegrationTests.java src\bank\integration\gui\GuiIntegrationTest.java
if errorlevel 1 exit /b 1
copy /y src\bank\view\*.fxml out\bank\view\ >nul
copy /y src\bank\view\*.css out\bank\view\ >nul

for %%T in (bank.model.BankingTests bank.persistence.DaoTests bank.controller.ControllerTests bank.integration.IntegrationTests) do (
    echo.
    echo === %%T ===
    java -cp "out;lib\h2.jar" %%T
)

echo.
echo === bank.integration.gui.GuiIntegrationTest ===
java -Dgui.screenshots=docs\screenshots --module-path "%FX%" --add-modules javafx.controls,javafx.fxml -cp "out;lib\h2.jar" bank.integration.gui.GuiIntegrationTest
