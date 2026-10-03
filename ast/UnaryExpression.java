package ast;

public abstract class UnaryExpression extends Expression {

    private final Expression expr;

    public UnaryExpression(int lineNum, int charPos, Expression expr) {
        super(lineNum, charPos);
        this.expr = expr;
    }

    public Expression expr() {
        return expr;
    }
}
