@echo off
setlocal
if not exist out call build.bat
if errorlevel 1 exit /b 1
java -cp "out;lib\mysql-connector-j-8.4.0.jar" com.sheroute.ui.Main
