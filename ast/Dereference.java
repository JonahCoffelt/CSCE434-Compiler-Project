package ast;

public class Dereference extends Expression {
    private final Expression expression;

    public Dereference(int lineNum, int charPos, Expression expression) {
        super(lineNum, charPos, null, null);
        this.expression = expression;
    }

    public Expression expression() {
        return expression;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
