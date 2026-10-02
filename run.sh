#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")"

CLI_JAR="lib/commons-cli-1.9.0.jar"

if [[ ! -f "$CLI_JAR" ]]; then
    echo "error: missing $CLI_JAR" >&2
    exit 1
fi

# Compiler.java / CompilerTester.java need ast/ and types/, which are not
# in the repo yet. Compile the parser toolchain that can actually run.
echo "Compiling..."
javac -cp "$CLI_JAR" \
    robusta/Token.java \
    robusta/Scanner.java \
    robusta/NonTerminal.java \
    robusta/Symbol.java \
    robusta/SymbolTable.java \
    robusta/Parser.java \
    robusta/ParserTester.java

if [[ $# -eq 0 ]]; then
    echo "Usage: $0 <source-file>"
    echo "       $0 -s <source-file> [-i <data-file>]"
    echo "Compiled successfully."
    exit 0
fi

if [[ "${1}" != -* ]]; then
    set -- -s "$@"
fi

echo "Running robusta.ParserTester $*"
java -cp ".:$CLI_JAR" robusta.ParserTester "$@"
