@echo off
echo ====================================
echo  智驾情报 - 本地构建 & 安装到手机
echo ====================================
echo.

REM 设置 Android SDK 路径
set ANDROID_HOME=D:\android-sdk
set PATH=%ANDROID_HOME%\platform-tools;%PATH%

REM 检查手机是否连接
echo [1/3] 检查手机连接...
adb devices
if errorlevel 1 (
    echo [警告] ADB 未找到，请确保 Android SDK 已安装
    pause
    exit /b 1
)

set DEVICE_COUNT=0
for /f "tokens=2" %%i in ('adb devices ^| findstr "device"') do set /a DEVICE_COUNT+=1
if %DEVICE_COUNT% equ 0 (
    echo [错误] 未检测到已连接的设备
    echo 请确保手机已开启开发者选项和 USB 调试
    pause
    exit /b 1
)
echo [成功] 检测到 %DEVICE_COUNT% 台设备

echo.
echo [2/3] 开始构建 APK...
cd /d %~dp0
call gradlew assembleDebug --console=plain --no-daemon

if errorlevel 1 (
    echo [错误] 构建失败！
    pause
    exit /b 1
)
echo [成功] APK 构建完成

echo.
echo [3/3] 安装到手机...
set APK_PATH=app\build\outputs\apk\debug\app-debug.apk
if not exist "%APK_PATH%" (
    echo [错误] APK 文件不存在：%APK_PATH%
    pause
    exit /b 1
)

adb install -r -d "%APK_PATH%"
if errorlevel 1 (
    echo [警告] 覆盖安装失败，尝试卸载后重新安装...
    adb uninstall com.autopilot.intelligence
    adb install "%APK_PATH%"
)

echo.
echo ====================================
echo  安装完成！请在手机上打开"智驾情报"
echo ====================================
pause
