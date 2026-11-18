@echo off
rem ============================================================
rem  Worklog 打包脚本：mvn clean package -> target\Worklog.war
rem  用法：双击本文件，或在命令行执行 package-Worklog.bat
rem ============================================================
setlocal
set JAVA_HOME=D:\jdkk
cd /d "%~dp0"

call mvn -B clean package -DskipTests
if errorlevel 1 goto failed

echo.
echo ============================================================
echo  BUILD OK
echo  %~dp0target\Worklog.war
echo  下一步：双击 deploy-Worklog.bat 部署到 D:\Tomcat_9
echo ============================================================
pause
exit /b 0

:failed
echo.
echo ============================================================
echo  BUILD FAILED - see the output above
echo ============================================================
pause
exit /b 1
