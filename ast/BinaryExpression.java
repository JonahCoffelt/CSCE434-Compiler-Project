package ast;

import robusta.Token;

public abstract class BinaryExpression extends Expression {

    private final Expression lhs;
    private final Expression rhs;
    private final Token operator;

    protected BinaryExpression(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos);
        this.lhs = lhs;
        this.rhs = rhs;
        this.operator = operator;
    }

    public Expression lhs() {
        return lhs;
    }

    public Expression rhs() {
        return rhs;
    }

    public Token operator() {
        return operator;
    }
}
