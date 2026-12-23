#!/usr/bin/env sh
set -eu
ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
cd "$ROOT"
mvn clean package
exec java --add-modules jdk.httpserver -jar target/banking-management-system-2.0.1.jar
