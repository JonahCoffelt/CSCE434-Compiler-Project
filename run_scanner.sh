#!/usr/bin/env bash
#
# Compile and compare Scanner output to tests/scanner/*.out
# Usage: ./run_scanner.sh

set -euo pipefail
cd "$(dirname "$0")"

if ! command -v javac >/dev/null 2>&1 || ! javac -version >/dev/null 2>&1; then
	if [[ -x /usr/libexec/java_home ]]; then
		export JAVA_HOME="$(/usr/libexec/java_home -v 21 2>/dev/null || /usr/libexec/java_home)"
		export PATH="$JAVA_HOME/bin:$PATH"
	fi
fi

if ! command -v javac >/dev/null 2>&1; then
	echo "Could not find javac. Install a JDK and try again."
	exit 1
fi

mkdir -p out
echo "Compiling..."
javac -cp "lib/commons-cli-1.9.0.jar" -d out robusta/*.java

fail=0
echo "Running scanner tests..."
shopt -s nullglob
for txt in tests/scanner/*.txt; do
	name="$(basename "$txt" .txt)"
	expected="tests/scanner/${name}.out"
	echo "Running $name"
	if [[ ! -f "$expected" ]]; then
		echo "Test: $name failed (missing $expected)"
		fail=1
		continue
	fi
	if ! java -cp "out:lib/commons-cli-1.9.0.jar" robusta.ScannerTester -s "$txt" | \
		diff --ignore-all-space - "$expected"; then
		echo "Test: $name failed"
		fail=1
	fi
done

if [[ $fail -eq 1 ]]; then
	echo "Some tests failed"
	exit 1
else
	echo "All tests passed!!"
	exit 0
fi
