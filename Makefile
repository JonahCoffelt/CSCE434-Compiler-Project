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
	robusta/Compiler.java \
	robusta/CompilerTester.java \
	robusta/CompilerTester3.java \
	robusta/Interpreter.java \
	robusta/ScannerTester.java \
	robusta/DLX.java \

AST_SOURCES   := $(wildcard ast/*.java)
TYPES_SOURCES := $(wildcard types/*.java)
IR_SOURCES    := $(wildcard ir/*.java) $(wildcard ir/tac/*.java) $(wildcard ir/cfg/*.java)
RA_SOURCES    := $(wildcard ra/*.java)
CODEGEN_SOURCES := $(wildcard code_gen/*.java) $(wildcard code_gen/instructions/*.java)

SOURCES := $(ROBUSTA_SOURCES) $(AST_SOURCES) $(TYPES_SOURCES) $(IR_SOURCES) $(RA_SOURCES) $(CODEGEN_SOURCES)

# make test | make test parser | make test scanner | make test types | make test interpreter | make test backend
TEST_FILTER := $(strip $(filter parser scanner types interpreter backend,$(MAKECMDGOALS)))
ifeq ($(TEST_FILTER),)
  RUN_PARSER      := 1
  RUN_SCANNER     := 1
  RUN_TYPES       := 1
  RUN_INTERPRETER := 1
  RUN_BACKEND     := 1
else
  RUN_PARSER      := $(if $(filter parser,$(TEST_FILTER)),1,0)
  RUN_SCANNER     := $(if $(filter scanner,$(TEST_FILTER)),1,0)
  RUN_TYPES       := $(if $(filter types,$(TEST_FILTER)),1,0)
  RUN_INTERPRETER := $(if $(filter interpreter,$(TEST_FILTER)),1,0)
  RUN_BACKEND     := $(if $(filter backend,$(TEST_FILTER)),1,0)
endif

.PHONY: all robusta graph dlx parser scanner types interpreter backend run clean submit test _test_parser _test_scanner _test_types _test_interpreter _test_backend

all:
	javac -cp $(CLI_JAR) $(SOURCES)

robusta:
	javac -cp $(CLI_JAR) $(SOURCES)

# Compile alone: `make parser`. With `make test parser`, only selects parser tests (no second build).
parser:
ifeq ($(filter test,$(MAKECMDGOALS)),)
	javac -cp $(CLI_JAR) $(SOURCES)
else
	@:
endif

scanner:
	@:

types:
	@:

interpreter:
	@:

backend:
	@:

run: all

# make graph FILE=tests/interpreter/private_test003.txt [OPT="-o cf -o dce -loop"]
# Writes graphs/<name>_pre.{dot,pdf} (before optimization) and graphs/<name>_post.{dot,pdf} (after), then opens both PDFs.
graph:
	@javac -cp $(CLI_JAR) $(SOURCES)
	@if [ -z "$(FILE)" ]; then echo 'usage: make graph FILE=path/to/program.txt [OPT="-o cf ..."]'; exit 1; fi
	@if [ ! -f "$(FILE)" ]; then echo "No such file: $(FILE)"; exit 1; fi
	@mkdir -p graphs
	@name=$$(basename "$(FILE)" .txt); \
	out=$$(java -cp $(CP) robusta.CompilerTester -s "$(FILE)" -cfg screen $(OPT) 2>&1); \
	if ! printf '%s\n' "$$out" | grep -q '^digraph'; then \
		printf '%s\n' "$$out"; \
		echo "No graph produced for $(FILE)"; \
		exit 1; \
	fi; \
	printf '%s\n' "$$out" | awk '/^Before optimization/{exit} 1'; \
	printf '%s\n' "$$out" | awk '/^Before optimization/{f=1;next} /^After optimization/{f=0} f && !/^---/' > graphs/$${name}_pre.dot; \
	printf '%s\n' "$$out" | awk '/^After optimization/{f=1;next} f && !/^---/' > graphs/$${name}_post.dot; \
	dot -Tpdf graphs/$${name}_pre.dot -o graphs/$${name}_pre.pdf && \
	dot -Tpdf graphs/$${name}_post.dot -o graphs/$${name}_post.pdf && \
	echo "Wrote graphs/$${name}_pre.pdf and graphs/$${name}_post.pdf"

# make dlx FILE=path/to/program.txt [IN=path/to/input.in] [NR=24] [OPT="-o cf -o dce -loop"]
# Compiles the program to DLX and runs it on the simulator.
# IN defaults to the .in file next to FILE, if there is one.
dlx:
	@javac -cp $(CLI_JAR) $(SOURCES)
	@if [ -z "$(FILE)" ]; then echo 'usage: make dlx FILE=path/to/program.txt [IN=input.in] [NR=24] [OPT="-o cf ..."]'; exit 1; fi
	@if [ ! -f "$(FILE)" ]; then echo "No such file: $(FILE)"; exit 1; fi
	@in="$(IN)"; \
	if [ -z "$$in" ] && [ -f "$${FILE%.txt}.in" ]; then in="$${FILE%.txt}.in"; fi; \
	if [ -n "$$in" ]; then \
		java -cp $(CP) robusta.CompilerTester -s "$(FILE)" -i "$$in" -nr $(or $(NR),24) $(OPT); \
	else \
		java -cp $(CP) robusta.CompilerTester -s "$(FILE)" -nr $(or $(NR),24) $(OPT); \
	fi

clean:
	rm -f robusta/*.class ast/*.class types/*.class ir/*.class ir/tac/*.class ir/cfg/*.class ra/*.class code_gen/*.class code_gen/instructions/*.class
	find . -path ./.git -prune -o \( -name '*.asm' -o -name '*.o' -o -name 'record_*.txt' \) -type f -print -exec rm -f {} +

# Builds first to catch compile errors, then zips only .java sources with folder structure kept
submit: all
	rm -f submission.zip
	zip -r submission.zip robusta ast types ir ra code_gen -i '*.java'

test: robusta
	@fail=0; \
	if [ $(RUN_PARSER) -eq 1 ]; then $(MAKE) -s _test_parser || fail=1; fi; \
	if [ $(RUN_SCANNER) -eq 1 ]; then $(MAKE) -s _test_scanner || fail=1; fi; \
	if [ $(RUN_TYPES) -eq 1 ]; then $(MAKE) -s _test_types || fail=1; fi; \
	if [ $(RUN_INTERPRETER) -eq 1 ]; then $(MAKE) -s _test_interpreter || fail=1; fi; \
	if [ $(RUN_BACKEND) -eq 1 ]; then $(MAKE) -s _test_backend || fail=1; fi; \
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

_test_types:
	@fail=0; \
	echo "Running typechecking tests..."; \
	for txt in tests/typechecking/*.txt; do \
		[ -e "$$txt" ] || continue; \
		name=$$(basename "$$txt" .txt); \
		if echo "$$name" | grep -Eq '^test_F26_[0-9]+'; then \
			prefix=$$(echo "$$name" | sed -E 's/^(test_F26_[0-9]+).*/\1/'); \
			expected="tests/typechecking/$${prefix}.out"; \
		else \
			expected="tests/typechecking/$${name}.out"; \
		fi; \
		echo "Running $$name"; \
		if [ ! -f "$$expected" ]; then \
			echo "Test: $$name skipped (missing $$expected)"; \
			continue; \
		fi; \
		actual=$$(java -cp $(CP) robusta.CompilerTester3 -s "$$txt" 2>&1 || true); \
		if ! printf '%s\n' "$$actual" | diff --ignore-all-space - "$$expected"; then \
			echo "Test: $$name failed"; \
			fail=1; \
		fi; \
	done; \
	exit $$fail

_test_interpreter:
	@fail=0; \
	echo "Running interpreter tests..."; \
	for txt in tests/interpreter/*.txt; do \
		[ -e "$$txt" ] || continue; \
		name=$$(basename "$$txt" .txt); \
		if echo "$$name" | grep -Eq '^test_F26_[0-9]+'; then \
			prefix=$$(echo "$$name" | sed -E 's/^(test_F26_[0-9]+).*/\1/'); \
			expected="tests/interpreter/$${prefix}.out"; \
			input="tests/interpreter/$${prefix}.in"; \
		else \
			expected="tests/interpreter/$${name}.out"; \
			input="tests/interpreter/$${name}.in"; \
		fi; \
		echo "Running $$name"; \
		if [ ! -f "$$expected" ]; then \
			echo "Test: $$name skipped (missing $$expected)"; \
			continue; \
		fi; \
		if [ -f "$$input" ]; then \
			actual=$$(java -cp $(CP) robusta.CompilerTester3 -s "$$txt" -i "$$input" -int 2>&1 || true); \
		else \
			actual=$$(java -cp $(CP) robusta.CompilerTester3 -s "$$txt" -int 2>&1 || true); \
		fi; \
		expected_text=$$(cat "$$expected"); \
		expected_tmp=$$(mktemp); \
		printf '%s\n' "$$expected_text" > "$$expected_tmp"; \
		if ! printf '%s\n' "$$actual" | diff --ignore-all-space - "$$expected_tmp"; then \
			echo "Test: $$name failed"; \
			fail=1; \
		fi; \
		rm -f "$$expected_tmp"; \
	done; \
	exit $$fail

# Each tests.meta line is name, opt words, num regs
# Opt words map to -max, -loop or -o word, regs default to 24, input falls back to dummy.in
# Only stdout is compared, stderr is shown when a test fails
_test_backend:
	@fail=0; \
	dir=tests/backend; \
	echo "Running backend tests..."; \
	while IFS=, read -r name opts nr || [ -n "$$name" ]; do \
		name=$$(echo "$$name" | tr -d '[:space:]'); \
		nr=$$(echo "$$nr" | tr -d '[:space:]'); \
		[ -n "$$name" ] || continue; \
		flags=""; \
		for w in $$opts; do \
			case "$$w" in \
				max) flags="$$flags -max" ;; \
				loop) flags="$$flags -loop" ;; \
				*) flags="$$flags -o $$w" ;; \
			esac; \
		done; \
		[ -n "$$nr" ] || nr=24; \
		label="$$name [$$(echo $$opts) | nr=$$nr]"; \
		src="$$dir/$$name.txt"; \
		expected="$$dir/$$name.out"; \
		input="$$dir/$$name.in"; \
		[ -f "$$input" ] || input="$$dir/dummy.in"; \
		echo "Running $$label"; \
		if [ ! -f "$$src" ]; then \
			echo "Test: $$label failed (missing $$src)"; \
			fail=1; \
			continue; \
		fi; \
		if [ ! -f "$$expected" ]; then \
			echo "Test: $$label skipped (missing $$expected)"; \
			continue; \
		fi; \
		err_tmp=$$(mktemp); \
		actual=$$(java -cp $(CP) robusta.CompilerTester -s "$$src" -i "$$input" -nr $$nr $$flags < /dev/null 2> "$$err_tmp" || true); \
		if ! printf '%s\n' "$$actual" | diff --ignore-all-space - "$$expected"; then \
			if [ -s "$$err_tmp" ]; then echo "stderr:"; cat "$$err_tmp"; fi; \
			echo "Test: $$label failed"; \
			fail=1; \
		fi; \
		rm -f "$$err_tmp"; \
	done < $$dir/tests.meta; \
	exit $$fail
