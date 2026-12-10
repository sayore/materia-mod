#!/usr/bin/env bash
set -euo pipefail

TARGET="${1:-all}"
LOADER="${2:-both}"
VERSIONS=(1.21.1 1.20.1)
[[ "$TARGET" == "all" ]] || VERSIONS=("$TARGET")

case "$LOADER" in
  fabric|forge|neoforge|both) ;;
  *) echo "Usage: $0 [all|1.21.1|1.20.1] [both|neoforge|forge|fabric]" >&2; exit 2 ;;
esac

use_jdk21() {
  if [[ -x "$HOME/.gradle/jdks/eclipse_adoptium-21-amd64-linux.2/bin/java" ]]; then
    export JAVA_HOME="$HOME/.gradle/jdks/eclipse_adoptium-21-amd64-linux.2"
    export PATH="$JAVA_HOME/bin:$PATH"
  fi
}

use_jdk17() {
  if [[ -x "$HOME/.gradle/jdks/eclipse_adoptium-17-amd64-linux.2/bin/java" ]]; then
    export JAVA_HOME="$HOME/.gradle/jdks/eclipse_adoptium-17-amd64-linux.2"
    export PATH="$JAVA_HOME/bin:$PATH"
  fi
}

failed=0
if [[ "$TARGET" == "all" ]]; then
  echo "== Running :core:test (Java 17) =="
  if ! (cd targets/1.21.1 && use_jdk21 && ./gradlew :core:test --no-daemon); then
    echo "FAILED: :core:test" >&2
    failed=1
  fi
fi

for v in "${VERSIONS[@]}"; do
  dir="targets/$v"
  [[ -d "$dir" ]] || { echo "Unknown target: $v" >&2; exit 2; }
  echo "== Building $v ($LOADER) =="
  if [[ "$v" == "1.20.1" ]]; then
    if [[ "$LOADER" == "fabric" || "$LOADER" == "both" ]]; then
      if ! (cd "$dir" && use_jdk21 && ./gradlew :fabric:build --no-daemon); then
        echo "FAILED: 1.20.1 / fabric" >&2
        failed=1
      fi
    fi
    if [[ "$LOADER" == "forge" || "$LOADER" == "both" ]]; then
      if ! (cd "$dir/forge" && use_jdk17 && ./gradlew build --no-daemon); then
        echo "FAILED: 1.20.1 / forge" >&2
        failed=1
      fi
    fi
    if [[ "$LOADER" == "neoforge" ]]; then
      echo "UNSUPPORTED: 1.20.1 / neoforge" >&2
      failed=1
    fi
  elif [[ "$v" == "1.21.1" ]]; then
    tasks=()
    case "$LOADER" in
      fabric) tasks=(:fabric:build) ;;
      neoforge) tasks=(:neoforge:build) ;;
      both) tasks=(:neoforge:build :fabric:build) ;;
      forge) echo "UNSUPPORTED: 1.21.1 / forge" >&2; failed=1; continue ;;
    esac
    if ! (cd "$dir" && use_jdk21 && ./gradlew "${tasks[@]}" --no-daemon); then
      echo "FAILED: 1.21.1 / $LOADER" >&2
      failed=1
    fi
  fi
done

exit "$failed"
