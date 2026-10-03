package ast;

import robusta.Token;

public abstract class UnaryExpression extends Expression {

    private final Expression expr;
    private final Token operator;

    public UnaryExpression(int lineNum, int charPos, Expression expr, Token operator) {
        super(lineNum, charPos);
        this.expr = expr;
        this.operator = operator;
    }

    public Expression expr() {
        return expr;
    }

    public Token operator() {
        return operator;
    }
}
