package ast;

import robusta.Token;

public class FunctionCall extends Expression implements Statement {
    private final Token function;
    private final ArgumentList arguments;

    public FunctionCall(int lineNum, int charPos, Token function, ArgumentList arguments) {
        super(lineNum, charPos);
        this.function = function;
        this.arguments = arguments;
    }

    public Token function() {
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
