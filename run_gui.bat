@echo off
cd /d "%~dp0"
if not exist out mkdir out
echo [1/2] Compiling...
javac -encoding UTF-8 -d out *.java
if errorlevel 1 goto fail
echo [2/2] Starting GUI...
start "" javaw -cp out Gui
exit /b
:fail
echo.
echo ****** COMPILE FAILED ******
echo Please read the error message above.
pause
exit /b