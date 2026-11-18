@echo off
rem ============================================================
rem  Worklog 演示数据一键重灌
rem  做什么：DROP 库 -> 建 8 张表 -> 灌演示数据
rem  关键点：演示数据的日期全部用 CURDATE() 相对生成，
rem          所以不管哪一天跑，日报都落在"最近 6 天"、周报落在"本周/上周"。
rem  什么时候跑：答辩前 10 秒、换电脑、把仓库 clone 下来第一次跑。
rem ============================================================
setlocal enabledelayedexpansion

set DB_USER=root
set DB_PASS=123456
set SQL_FILE=%~dp0sql\init.sql

if not exist "%SQL_FILE%" (
    echo [ERROR] sql\init.sql not found.
    goto :fail
)

rem ---------- 1. 找 mysql.exe：先 PATH，再常见安装目录 ----------
set MYSQL=
where mysql >nul 2>nul && set MYSQL=mysql
if "%MYSQL%"=="" (
    for /d %%D in ("C:\Program Files\MySQL\MySQL Server *") do (
        if exist "%%D\bin\mysql.exe" set MYSQL=%%D\bin\mysql.exe
    )
)
if "%MYSQL%"=="" (
    if exist "D:\xampp\mysql\bin\mysql.exe" set MYSQL=D:\xampp\mysql\bin\mysql.exe
)
if "%MYSQL%"=="" (
    echo [ERROR] mysql.exe not found.
    echo         Add MySQL\bin to PATH, or edit the MYSQL detection block in this file.
    goto :fail
)
echo [INFO] mysql: %MYSQL%

rem ---------- 2. 二次确认：会清空现有业务数据 ----------
echo.
echo [WARN] Database "worklog" will be DROPPED and rebuilt with demo data.
echo        Anything you typed by hand in the browser will be gone.
choice /c YN /m "Continue"
if errorlevel 2 goto :cancel

rem ---------- 3. 导入（--default-character-set 必须加，否则中文乱码） ----------
"%MYSQL%" -u%DB_USER% -p%DB_PASS% --default-character-set=utf8mb4 < "%SQL_FILE%"
if errorlevel 1 (
    echo.
    echo [ERROR] Import failed. Check that:
    echo         1) MySQL service is running;
    echo         2) the password above matches (default 123456);
    echo         3) the account can DROP / CREATE databases.
    goto :fail
)

echo.
echo [OK] worklog rebuilt. Demo reports are dated relative to TODAY.
echo.
echo      admin   / 123456   system admin
echo      boss    / 123456   executive
echo      liyue   / 123456   dept leader (tech)
echo      wangfan / 123456   employee
echo.
echo      Restart Tomcat if it was running (Druid pool holds old connections).
goto :end

:cancel
echo [INFO] cancelled, nothing changed.
goto :end

:fail
pause
exit /b 1

:end
pause
