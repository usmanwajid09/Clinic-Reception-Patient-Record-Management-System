@echo off
setlocal
echo ========================================================
echo Running Clinic Backend and UI Verification Suite
echo ========================================================

if not exist bin mkdir bin

set JAVAC_BIN=javac
set JAVA_BIN=java
if exist "C:\Program Files\Microsoft\jdk-21.0.13.21-hotspot\bin\javac.exe" (
    set "JAVAC_BIN=C:\Program Files\Microsoft\jdk-21.0.13.21-hotspot\bin\javac.exe"
    set "JAVA_BIN=C:\Program Files\Microsoft\jdk-21.0.13.21-hotspot\bin\java.exe"
)

"%JAVAC_BIN%" -encoding UTF-8 -cp "lib/*;bin" -d bin test\com\clinic\BackendVerificationTest.java
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Test compilation failed.
    exit /b 1
)

"%JAVA_BIN%" -cp "lib/*;bin" com.clinic.BackendVerificationTest
set TEST_ERR=%ERRORLEVEL%
endlocal & exit /b %TEST_ERR%
