@echo off
setlocal
set ROOT=%~dp0..
set BUILD=%ROOT%\.test-build
set MAIN_OUT=%BUILD%\main
set TEST_OUT=%BUILD%\test
if exist "%BUILD%" rmdir /s /q "%BUILD%"
mkdir "%MAIN_OUT%"
mkdir "%TEST_OUT%"
for /r "%ROOT%\src" %%f in (*.java) do echo "%%f">>"%BUILD%\main-sources.txt"
javac --release 21 --add-modules jdk.httpserver -d "%MAIN_OUT%" @"%BUILD%\main-sources.txt"
if errorlevel 1 exit /b 1
xcopy "%ROOT%\resources\*" "%MAIN_OUT%\" /E /I /Y >nul
for /r "%ROOT%\test" %%f in (*.java) do echo "%%f">>"%BUILD%\test-sources.txt"
javac --release 21 --add-modules jdk.httpserver -cp "%MAIN_OUT%" -d "%TEST_OUT%" @"%BUILD%\test-sources.txt"
if errorlevel 1 exit /b 1
java --add-modules jdk.httpserver -ea -cp "%MAIN_OUT%;%TEST_OUT%" com.bankapp.AllTests
if errorlevel 1 exit /b 1
rmdir /s /q "%BUILD%"
endlocal
