@echo off
chcp 65001 >nul
echo ===================================================
echo        Seal 安卓视频下载器 本地快速打包脚本
echo ===================================================
echo.

if not defined JAVA_HOME (
    where java >nul 2>nul
    if %errorlevel% neq 0 (
        echo [错误] 未检测到 Java 环境！
        echo 编译 Android 项目需要 JDK 21 或 JDK 17。
        echo 请先安装 JDK 21 (例如 Eclipse Adoptium Temurin 21)，并配置 JAVA_HOME。
        echo.
        echo 推荐使用 GitHub Actions 自动云编译（已内置于 .github/workflows/build_apk.yml）：
        echo 将代码推送到 GitHub 仓库即可在 Actions 页面一键下载编译好的 APK。
        echo ===================================================
        pause
        exit /b 1
    )
)

echo [1/2] 正在清理与准备 Gradle 构建环境...
call gradlew.bat clean

echo [2/2] 正在编译 R8 优化的 Release APK 安装包...
call gradlew.bat assembleGenericRelease

if %errorlevel% equ 0 (
    echo.
    echo ===================================================
    echo [成功] APK 打包完成！
    echo 安装包路径: app\build\outputs\apk\generic\release\
    echo ===================================================
) else (
    echo.
    echo [错误] 编译失败，请检查上方日志。
)

pause
