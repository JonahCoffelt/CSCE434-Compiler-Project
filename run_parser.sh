#!/usr/bin/env bash
#
# Compile and compare Parser output to tests/parser/*.out
# Usage: ./run_parser.sh
#
# Expected files are matched by test number prefix, e.g.
#   test_F26_01_arrays.txt  ->  test_F26_01.out
#   test_F26_00.txt         ->  test_F26_00.out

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
echo "Running parser tests..."
shopt -s nullglob
for txt in tests/parser/*.txt; do
	name="$(basename "$txt" .txt)"
	# Map test_F26_01_arrays -> test_F26_01.out
	if [[ "$name" =~ ^(test_F26_[0-9]+) ]]; then
		expected="tests/parser/${BASH_REMATCH[1]}.out"
	else
		expected="tests/parser/${name}.out"
	fi

	echo "Running $name"
	if [[ ! -f "$expected" ]]; then
		echo "Test: $name skipped (missing $expected)"
		continue
	fi

	# ParserTester exits non-zero on syntax errors; still compare stdout
	actual="$(java -cp "out:lib/commons-cli-1.9.0.jar" robusta.ParserTester -s "$txt" 2>&1 || true)"
	if ! printf '%s\n' "$actual" | diff --ignore-all-space - "$expected"; then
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
