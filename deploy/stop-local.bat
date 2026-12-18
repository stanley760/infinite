@echo off
REM Windows 双击入口：调用 Git Bash 执行停止脚本（参数可选 --down 一并停止中间件容器）
bash "%~dp0stop-local.sh" %*
pause
