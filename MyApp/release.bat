@echo off
chcp 65001 >nul
setlocal EnableDelayedExpansion
cd /d "%~dp0"

echo Студия Черненко - сборка релизного APK
echo.

if exist "%ProgramFiles%\Android\Android Studio\jbr" (
    if not defined JAVA_HOME set "JAVA_HOME=%ProgramFiles%\Android\Android Studio\jbr"
)
if exist "%LOCALAPPDATA%\Programs\Android Studio\jbr" (
    if not defined JAVA_HOME set "JAVA_HOME=%LOCALAPPDATA%\Programs\Android Studio\jbr"
)

set "JAVA_OK="
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA_OK=1"
if not defined JAVA_OK (
    where java >nul 2>nul
    if not errorlevel 1 set "JAVA_OK=1"
)
if not defined JAVA_OK (
    echo [ОШИБКА] Java не найдена.
    echo Установите Android Studio ^(она включает JDK^) и запустите снова.
    pause
    exit /b 1
)

if not exist "keystore.properties" (
    echo Первый запуск: создаём ключ подписи.
    echo Пароль можно придумать любой, но ЗАПОМНИТЕ его: без ключа обновления невозможны.
    echo В пароле лучше не использовать символ "!".
    echo.
    set /p STORE_PASS=Пароль хранилища: 
    set /p KEY_PASS=Пароль ключа ^(Enter = как у хранилища^): 
    if "!KEY_PASS!"=="" set "KEY_PASS=!STORE_PASS!"

    set "KEYTOOL=keytool"
    where keytool >nul 2>nul
    if errorlevel 1 (
        set "KEYTOOL=%ProgramFiles%\Android\Android Studio\jbr\bin\keytool.exe"
        if not exist "!KEYTOOL!" set "KEYTOOL=%LOCALAPPDATA%\Programs\Android Studio\jbr\bin\keytool.exe"
        if not exist "!KEYTOOL!" (
            echo [ОШИБКА] keytool не найден. Установите Android Studio.
            pause
            exit /b 1
        )
    )

    "!KEYTOOL!" -genkeypair -v -keystore studio-release.jks -alias studio ^
        -keyalg RSA -keysize 2048 -validity 10000 ^
        -storepass !STORE_PASS! -keypass !KEY_PASS! ^
        -dname "CN=Studio Chernenko, O=Studio, C=RU"
    if errorlevel 1 (
        echo [ОШИБКА] Не удалось создать ключ.
        pause
        exit /b 1
    )

    > keystore.properties echo storeFile=studio-release.jks
    >> keystore.properties echo storePassword=!STORE_PASS!
    >> keystore.properties echo keyAlias=studio
    >> keystore.properties echo keyPassword=!KEY_PASS!
    echo Ключ создан: studio-release.jks
    echo.
)

echo Сборка релиза...
call gradlew.bat clean assembleRelease
if errorlevel 1 (
    echo [ОШИБКА] Сборка не удалась. Проверьте сообщения выше.
    pause
    exit /b 1
)

if not exist "Release" mkdir "Release"
copy /y "app\build\outputs\apk\release\app-release.apk" "Release\StudiyaChernenko-release.apk" >nul
if errorlevel 1 (
    echo [ОШИБКА] APK не найден. Проверьте подпись и лог сборки.
    pause
    exit /b 1
)

echo.
echo ГОТОВО: Release\StudiyaChernenko-release.apk
echo.
start "" "Release"
pause
