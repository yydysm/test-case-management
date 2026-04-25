@echo off
chcp 65001 >nul
title 软件测试用例管理平台 - 启动中

echo ================================================
echo   软件测试用例管理平台 一键启动脚本
echo ================================================
echo.

:: ---- 检查并打包后端 ----
echo [1/3] 检查后端 jar 包...
if not exist "d:\代码\project_manage\backend\target\project-manage-backend-1.0.0.jar" (
    echo       jar 包不存在，正在编译打包，请稍候...
    cd /d "d:\代码\project_manage\backend"
    call mvn -DskipTests package -q
    if errorlevel 1 (
        echo [错误] 后端打包失败，请检查 Maven 环境！
        pause
        exit /b 1
    )
    echo       后端打包完成！
) else (
    echo       jar 包已存在，跳过打包。
)
echo.

:: ---- 检查并安装前端依赖 ----
echo [2/3] 检查前端依赖...
if not exist "d:\代码\project_manage\frontend\node_modules" (
    echo       node_modules 不存在，正在安装依赖，请稍候（首次约3-5分钟）...
    cd /d "d:\代码\project_manage\frontend"
    call npm install --silent
    if errorlevel 1 (
        echo [错误] 前端依赖安装失败，请检查 Node.js 环境！
        pause
        exit /b 1
    )
    echo       前端依赖安装完成！
) else (
    echo       node_modules 已存在，跳过安装。
)
echo.

:: ---- 启动后端 ----
echo [3/3] 启动服务...
echo       正在启动后端 (Spring Boot:8080)...
start "后端服务-8080" cmd /k "title 后端服务-8080 && cd /d d:\代码\project_manage\backend && java -jar target\project-manage-backend-1.0.0.jar"

echo       等待后端启动 (20秒)...
timeout /t 20 /nobreak >nul

:: ---- 启动前端 ----
echo       正在启动前端 (Vite:5173)...
start "前端服务-5173" cmd /k "title 前端服务-5173 && cd /d d:\代码\project_manage\frontend && npm run dev"

echo       等待前端启动 (8秒)...
timeout /t 8 /nobreak >nul

echo.
echo ================================================
echo   启动完成！
echo.
echo   前端地址: http://localhost:5173
echo   后端地址: http://localhost:8080/api
echo.
echo   账号列表:
echo     admin     / admin123    (超级管理员)
echo     test_lead / Test@1234   (测试组长)
echo     tester01  / Test@1234   (测试工程师)
echo     dev01     / Test@1234   (开发工程师)
echo     viewer01  / Test@1234   (只读访客)
echo.
echo   注意: 请勿关闭弹出的两个黑色窗口！
echo ================================================
echo.

start http://localhost:5173

pause
