#!/bin/bash
#
# Gradle wrapper script for Android
#

set -e

APP_HOME=$(cd "$(dirname "$0")" && pwd)
GRADLE_WRAPPER_JAR="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$GRADLE_WRAPPER_JAR" ]; then
    echo "Downloading Gradle wrapper..."
    mkdir -p "$(dirname "$GRADLE_WRAPPER_JAR")"
    curl -L -o "$GRADLE_WRAPPER_JAR" "https://repo.gradle.org/gradle/wrapper/gradle-wrapper-8.5.jar"
fi

exec java -jar "$GRADLE_WRAPPER_JAR" "$@"
