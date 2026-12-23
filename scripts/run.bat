@echo off
setlocal
set ROOT=%~dp0..
cd /d "%ROOT%"
call mvn clean package
if errorlevel 1 exit /b 1
java --add-modules jdk.httpserver -jar target\banking-management-system-2.0.1.jar
endlocal
