@echo off
setlocal
set "GRADLE_VERSION=8.13"
set "GRADLE_HOME_LOCAL=%USERPROFILE%\.gradle\finmate-bootstrap\gradle-%GRADLE_VERSION%"
if exist "%GRADLE_HOME_LOCAL%\bin\gradle.bat" goto run_gradle
set "GRADLE_ZIP=%TEMP%\gradle-%GRADLE_VERSION%-bin.zip"
set "GRADLE_TMP=%TEMP%\finmate-gradle-bootstrap"
echo Downloading Gradle %GRADLE_VERSION% for the first run...
powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%GRADLE_ZIP%'; if (Test-Path '%GRADLE_TMP%') { Remove-Item '%GRADLE_TMP%' -Recurse -Force }; Expand-Archive -Path '%GRADLE_ZIP%' -DestinationPath '%GRADLE_TMP%' -Force; New-Item -ItemType Directory -Force -Path '%USERPROFILE%\.gradle\finmate-bootstrap' | Out-Null; Move-Item '%GRADLE_TMP%\gradle-%GRADLE_VERSION%' '%GRADLE_HOME_LOCAL%' -Force"
if errorlevel 1 exit /b 1
:run_gradle
call "%GRADLE_HOME_LOCAL%\bin\gradle.bat" %*
exit /b %ERRORLEVEL%
