CLI_JAR := lib/commons-cli-1.9.0.jar
CP      := .:$(CLI_JAR)

# Compiler.java / CompilerTester.java need ast/ and types/, which are not
# in the repo yet. Build the parser toolchain that can actually run.
SOURCES := \
	robusta/Token.java \
	robusta/Scanner.java \
	robusta/NonTerminal.java \
	robusta/Symbol.java \
	robusta/SymbolTable.java \
	robusta/Parser.java \
	robusta/ParserTester.java

.PHONY: all run clean

all:
	javac -cp $(CLI_JAR) $(SOURCES)

# make run SRC=program.txt
# make run SRC=program.txt IN=data.txt
run: all
	@if [ -z "$(SRC)" ]; then \
		echo "Usage: make run SRC=program.txt [IN=data.txt]"; \
		exit 1; \
	fi
	java -cp $(CP) robusta.ParserTester -s $(SRC) $(if $(IN),-i $(IN))

clean:
	rm -f robusta/*.class
