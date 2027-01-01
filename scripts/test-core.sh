#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=$(mktemp -d); trap 'rm -rf "$out"' EXIT
javac --release 21 -Xlint:all -Werror -d "$out" src/main/java/com/thirteenalter/eternalfriends/core/*.java tests/com/thirteenalter/eternalfriends/core/*.java
java -cp "$out" com.thirteenalter.eternalfriends.core.CoreTest
