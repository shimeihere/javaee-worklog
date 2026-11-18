@echo off
rem ============================================================
rem  Worklog 部署脚本：拷贝 war 到 Tomcat 9，必要时启动 Tomcat
rem  前置：已经执行过 package-Worklog.bat，存在 target\Worklog.war
rem ============================================================
setlocal
set TC=D:\Tomcat_9
set WAR=%~dp0target\Worklog.war

if not exist "%WAR%" (
    echo [ERROR] target\Worklog.war not found. Run package-Worklog.bat first.
    pause
    exit /b 1
)

if not exist "%TC%\webapps" (
    echo [ERROR] Tomcat 9 not found at %TC%
    pause
    exit /b 1
)

copy /y "%WAR%" "%TC%\webapps\Worklog.war" >nul
if errorlevel 1 (
    echo [ERROR] copy failed. Is Tomcat holding the file? Stop Tomcat and retry.
    pause
    exit /b 1
)
echo [OK] copied Worklog.war to %TC%\webapps

netstat -ano | findstr ":8080 " | findstr LISTENING >nul
if errorlevel 1 (
    echo [INFO] port 8080 is free, starting Tomcat...
    if exist "%TC%\start-tomcat9.bat" (
        call "%TC%\start-tomcat9.bat"
    ) else (
        call "%TC%\bin\startup.bat"
    )
) else (
    echo [INFO] Tomcat already listening on 8080 - war will hot-deploy in a few seconds.
)

echo.
echo Open: http://localhost:8080/Worklog/
pause
