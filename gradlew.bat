@echo off
setlocal

set APP_HOME=%~dp0
set GRADLE_WRAPPER_JAR=%APP_HOME%gradle\wrapper\gradle-wrapper.jar

if not exist "%GRADLE_WRAPPER_JAR%" (
    echo Downloading Gradle wrapper...
    mkdir "%APP_HOME%gradle\wrapper" 2>nul
    curl -L -o "%GRADLE_WRAPPER_JAR%" "https://repo.gradle.org/gradle/wrapper/gradle-wrapper-8.5.jar"
)

java -jar "%GRADLE_WRAPPER_JAR%" %*
