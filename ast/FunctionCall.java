package ast;

import robusta.Symbol;

public class FunctionCall extends Expression implements Statement {
    private final Symbol function;
    private final ArgumentList arguments;

    public FunctionCall(int lineNum, int charPos, Symbol function, ArgumentList arguments) {
        super(lineNum, charPos, null, null);
        this.function = function;
        this.arguments = arguments;
    }

    public Symbol function() {
        return function;
    }

    public ArgumentList arguments() {
        return arguments;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
