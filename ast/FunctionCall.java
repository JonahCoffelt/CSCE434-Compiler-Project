package ast;

import robusta.Symbol;

public class FunctionCall extends Statement {
    private final Symbol function;
    private final ArgumentList arguments;

    public FunctionCall(int lineNum, int charPos, Symbol function, ArgumentList arguments) {
        super(lineNum, charPos);
        this.function = function;
        this.arguments = arguments;
    }

    public Symbol getFunction() {
        return function;
    }

    public ArgumentList getArguments() {
        return arguments;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
