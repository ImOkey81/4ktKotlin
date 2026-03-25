#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$ROOT_DIR"

if command -v javac >/dev/null 2>&1; then
  :
elif [ -x "$HOME/.jdks/ms-21.0.8/bin/javac" ]; then
  export JAVA_HOME="$HOME/.jdks/ms-21.0.8"
  export PATH="$JAVA_HOME/bin:$PATH"
elif [ -x "$HOME/android-studio-2025.1.3.7-linux/android-studio/jbr/bin/javac" ]; then
  export JAVA_HOME="$HOME/android-studio-2025.1.3.7-linux/android-studio/jbr"
  export PATH="$JAVA_HOME/bin:$PATH"
else
  echo "JDK с javac не найден. Установи JDK 21+" >&2
  exit 1
fi

./gradlew -p app/src/server --settings-file "$ROOT_DIR/app/src/server/settings.gradle.kts" installDist
exec "$ROOT_DIR/app/src/server/build/install/therdtask-server/bin/therdtask-server"
