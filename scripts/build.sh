#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
bash ./gradlew clean build
echo "Готово: build/libs/WarIndustry.jar"
