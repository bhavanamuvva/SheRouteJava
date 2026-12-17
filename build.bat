@echo off
setlocal
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -cp "lib\mysql-connector-j-8.4.0.jar" -d out @sources.txt
if errorlevel 1 (
    del sources.txt
    echo Build failed.
    exit /b 1
)
del sources.txt
echo Build succeeded. Classes written to out\
