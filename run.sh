#!/bin/bash
mkdir -p bin
javac -d bin src/planning/*.java || exit 1
echo "[OK] Compilation réussie"
java -cp bin planning.Main
