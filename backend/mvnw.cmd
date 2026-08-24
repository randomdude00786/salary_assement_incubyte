@REM ----------------------------------------------------------------------------
@REM Maven Wrapper Batch Script
@REM ----------------------------------------------------------------------------
@echo off
setlocal

set "DIR=%~dp0"
set "WRAPPER_JAR=%DIR%.mvn\wrapper\maven-wrapper.jar"

if "%DIR:~-1%"=="\" set "DIR=%DIR:~0,-1%"

if exist "%WRAPPER_JAR%" (
    java -Dmaven.multiModuleProjectDirectory="%DIR%" -cp "%WRAPPER_JAR%" org.apache.maven.wrapper.MavenWrapperMain %*
) else (
    echo Error: Could not find maven-wrapper.jar in %DIR%\.mvn\wrapper
    exit /b 1
)
