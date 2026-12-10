@echo off
setlocal EnableExtensions
cd /d "%~dp0"
set "PROJECT=%CD%"
set "SDK=%PROJECT%\sdk"
set "OUT=%PROJECT%\out"
set "SRC=%PROJECT%\app\src\main"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
where javac >nul 2>&1 || goto nojava
where keytool >nul 2>&1 || goto nojava
if not exist "%SDK%\cmdline-tools\latest\bin\sdkmanager.bat" (
    echo Preparing official Android tools from the local ZIP...
    powershell -NoProfile -Command "$ErrorActionPreference='Stop'; $z=@(Get-ChildItem -LiteralPath $env:PROJECT -Filter 'commandlinetools-win*_latest.zip' -File); if($z.Count -ne 1){throw 'Place exactly one official Windows Command-line Tools ZIP in this folder.'}; $dest=Join-Path $env:SDK 'cmdline-tools'; $tmp=Join-Path $env:SDK '_tools_extract'; New-Item -ItemType Directory -Force -Path $dest,$tmp | Out-Null; Expand-Archive -LiteralPath $z[0].FullName -DestinationPath $tmp -Force; Move-Item -LiteralPath (Join-Path $tmp 'cmdline-tools') -Destination (Join-Path $dest 'latest')"
    if errorlevel 1 goto fail
)
set "MANAGER=%SDK%\cmdline-tools\latest\bin\sdkmanager.bat"
set "BT=%SDK%\build-tools\35.0.0"
set "ANDROID_JAR=%SDK%\platforms\android-35\android.jar"
if not exist "%ANDROID_JAR%" goto packages
if not exist "%BT%\aapt2.exe" goto packages
goto build
:packages
echo Review the SDK licenses and accept them if you agree.
call "%MANAGER%" --sdk_root="%SDK%" "platforms;android-35" "build-tools;35.0.0"
if errorlevel 1 goto fail
:build
if not exist "%OUT%" mkdir "%OUT%"
if exist "%OUT%\classes" rmdir /s /q "%OUT%\classes"
if exist "%OUT%\dex" rmdir /s /q "%OUT%\dex"
if exist "%OUT%\classes" goto fail
if exist "%OUT%\dex" goto fail
if not exist "%OUT%\classes" mkdir "%OUT%\classes"
if not exist "%OUT%\dex" mkdir "%OUT%\dex"
"%BT%\aapt2.exe" compile --dir "%SRC%\res" -o "%OUT%\res.zip" || goto fail
"%BT%\aapt2.exe" link -I "%ANDROID_JAR%" --manifest "%SRC%\AndroidManifest.xml" --version-code 9 --version-name 1.6 -o "%OUT%\unsigned.apk" --auto-add-overlay -R "%OUT%\res.zip" || goto fail
javac -encoding UTF-8 --release 8 -classpath "%ANDROID_JAR%" -d "%OUT%\classes" "%SRC%\java\br\com\autohdmi\BootReceiver.java" "%SRC%\java\br\com\autohdmi\MainActivity.java" "%SRC%\java\br\com\autohdmi\BootGuardService.java" || goto fail
jar cf "%OUT%\classes.jar" -C "%OUT%\classes" . || goto fail
call "%BT%\d8.bat" --min-api 24 --lib "%ANDROID_JAR%" --output "%OUT%\dex" "%OUT%\classes.jar"
if errorlevel 1 goto fail
jar uf "%OUT%\unsigned.apk" -C "%OUT%\dex" classes.dex || goto fail
"%BT%\zipalign.exe" -f 4 "%OUT%\unsigned.apk" "%OUT%\aligned.apk" || goto fail
if not exist "%OUT%\local-test.jks" (
    keytool -genkeypair -keystore "%OUT%\local-test.jks" -storetype JKS -storepass android -keypass android -alias autohdmi -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=AutoHDMI local test" || goto fail
)
call "%BT%\apksigner.bat" sign --ks "%OUT%\local-test.jks" --ks-key-alias autohdmi --ks-pass pass:android --key-pass pass:android --out "%OUT%\AutoHDMI.apk" "%OUT%\aligned.apk"
if errorlevel 1 goto fail
call "%BT%\apksigner.bat" verify --verbose "%OUT%\AutoHDMI.apk"
if errorlevel 1 goto fail
"%BT%\aapt2.exe" dump permissions "%OUT%\AutoHDMI.apk" || goto fail
echo.
echo APK created: "%OUT%\AutoHDMI.apk"
echo No ADB commands were run. Test the APK on your device before distribution.
exit /b 0
:nojava
echo JDK not found. Install JDK 17 and open a new Command Prompt.
:fail
echo Build failed. Review the message above. Do not install an APK from an incomplete build.
exit /b 1
