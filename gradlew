#!/bin/sh
# Gradle wrapper script (POSIX)
set -e

APP_HOME="$(cd "$(dirname "$0")" && pwd)"
CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"

if [ ! -f "$CLASSPATH" ]; then
    echo "ERROR: gradle-wrapper.jar tidak ada di $CLASSPATH" >&2
    exit 1
fi

JAVACMD="${JAVA_HOME:+$JAVA_HOME/bin/java}"
if [ -z "$JAVACMD" ]; then
    JAVACMD="$(command -v java)"
fi
if [ -z "$JAVACMD" ]; then
    echo "ERROR: JAVA_HOME tidak diset dan java tidak ada di PATH" >&2
    exit 1
fi

exec "$JAVACMD" \
    -classpath "$CLASSPATH" \
    org.gradle.wrapper.GradleWrapperMain \
    "$@"