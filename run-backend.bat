@echo off
setlocal EnableDelayedExpansion

REM ============================================================================
REM RentFlow Backend Runner (Auto-selects JDK 21 without changing system default)
REM Usage:
REM   run-backend.bat                -> Runs Spring Boot (spring-boot:run)
REM   run-backend.bat clean test     -> Runs custom Maven goals with JDK 21
REM ============================================================================

set "ROOT_DIR=%~dp0"
set "JDK21_DIR="

if exist "C:\Program Files\Java\jdk-21.0.11\bin\java.exe" (
    set "JDK21_DIR=C:\Program Files\Java\jdk-21.0.11"
) else (
    for /d %%D in ("C:\Program Files\Java\jdk-21*") do (
        if exist "%%~fD\bin\java.exe" set "JDK21_DIR=%%~fD"
    )
)

if not defined JDK21_DIR (
    echo [ERROR] Khong tim thay JDK 21 trong "C:\Program Files\Java\jdk-21*".
    echo         Vui long cap nhat bien JDK21_DIR trong file run-backend.bat.
    pause
    exit /b 1
)

set "JAVA_HOME=%JDK21_DIR%"
set "PATH=%JAVA_HOME%\bin;%PATH%"

echo ============================================================
echo  RentFlow Backend - Using JAVA_HOME=%JAVA_HOME%
echo ============================================================
java -version
echo.

REM Load .env from project root if present
if exist "%ROOT_DIR%.env" (
    echo [INFO] Dang nap bien moi truong tu .env ...
    for /f "usebackq tokens=* delims=" %%L in ("%ROOT_DIR%.env") do (
        set "LINE=%%L"
        if not "!LINE!"=="" if not "!LINE:~0,1!"=="#" (
            for /f "tokens=1,* delims==" %%A in ("!LINE!") do (
                if not "%%A"=="" set "%%A=%%B"
            )
        )
    )
)

cd /d "%ROOT_DIR%backend"

if "%~1"=="" (
    echo [INFO] Khoi chay Spring Boot Backend...
    call mvnw.cmd spring-boot:run
) else (
    echo [INFO] Chay Maven: mvnw.cmd %*
    call mvnw.cmd %*
)

set "EXIT_CODE=%ERRORLEVEL%"
if not "%EXIT_CODE%"=="0" (
    echo.
    echo [ERROR] Backend ket thuc voi ma loi %EXIT_CODE%.
    pause
)

endlocal & exit /b %EXIT_CODE%
