CLI_JAR := lib/commons-cli-1.9.0.jar
CP      := .:$(CLI_JAR)

ROBUSTA_SOURCES := \
	robusta/Token.java \
	robusta/Scanner.java \
	robusta/NonTerminal.java \
	robusta/Symbol.java \
	robusta/SymbolTable.java \
	robusta/Parser.java \
	robusta/ParserTester.java \
	robusta/ScannerTester.java \

AST_SOURCES   := $(wildcard ast/*.java)
TYPES_SOURCES := $(wildcard types/*.java)

SOURCES := $(ROBUSTA_SOURCES) $(AST_SOURCES) $(TYPES_SOURCES)

# Optional filters: make test ARGS=--parser
# Or:              make test -- --parser
ARGS ?=
TEST_FILTER := $(strip $(filter --parser --scanner,$(ARGS) $(MAKECMDGOALS)))

.PHONY: all parser run clean test _test_parser _test_scanner --parser --scanner

all:
	javac -cp $(CLI_JAR) $(SOURCES)

parser:
	javac -cp $(CLI_JAR) $(ROBUSTA_SOURCES)

run: all

clean:
	rm -f robusta/*.class ast/*.class types/*.class

test: parser
	@fail=0; \
	run_parser=1; run_scanner=1; \
	if [ -n "$(TEST_FILTER)" ]; then \
		run_parser=0; run_scanner=0; \
		echo "$(TEST_FILTER)" | grep -q -- '--parser' && run_parser=1; \
		echo "$(TEST_FILTER)" | grep -q -- '--scanner' && run_scanner=1; \
	fi; \
	if [ $$run_parser -eq 1 ]; then $(MAKE) -s _test_parser || fail=1; fi; \
	if [ $$run_scanner -eq 1 ]; then $(MAKE) -s _test_scanner || fail=1; fi; \
	if [ $$fail -eq 1 ]; then \
		echo "Some tests failed"; \
		exit 1; \
	else \
		echo "All tests passed!!"; \
	fi

_test_parser:
	@fail=0; \
	echo "Running parser tests..."; \
	for txt in tests/parser/*.txt; do \
		[ -e "$$txt" ] || continue; \
		name=$$(basename "$$txt" .txt); \
		if echo "$$name" | grep -Eq '^test_F26_[0-9]+'; then \
			prefix=$$(echo "$$name" | sed -E 's/^(test_F26_[0-9]+).*/\1/'); \
			expected="tests/parser/$${prefix}.out"; \
		else \
			expected="tests/parser/$${name}.out"; \
		fi; \
		echo "Running $$name"; \
		if [ ! -f "$$expected" ]; then \
			echo "Test: $$name skipped (missing $$expected)"; \
			continue; \
		fi; \
		actual=$$(java -cp $(CP) robusta.ParserTester -s "$$txt" 2>&1 || true); \
		if ! printf '%s\n' "$$actual" | diff --ignore-all-space - "$$expected"; then \
			echo "Test: $$name failed"; \
			fail=1; \
		fi; \
	done; \
	exit $$fail

_test_scanner:
	@fail=0; \
	echo "Running scanner tests..."; \
	for txt in tests/scanner/*.txt; do \
		[ -e "$$txt" ] || continue; \
		name=$$(basename "$$txt" .txt); \
		expected="tests/scanner/$${name}.out"; \
		echo "Running $$name"; \
		if [ ! -f "$$expected" ]; then \
			echo "Test: $$name failed (missing $$expected)"; \
			fail=1; \
			continue; \
		fi; \
		if ! java -cp $(CP) robusta.ScannerTester -s "$$txt" | \
			diff --ignore-all-space - "$$expected"; then \
			echo "Test: $$name failed"; \
			fail=1; \
		fi; \
	done; \
	exit $$fail

# Swallow filter goals when using: make test -- --parser
--parser --scanner:
	@:
