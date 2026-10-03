package ast;

public class ArrayIndex extends Expression {
    private final Expression base;
    private final Expression index;

    public ArrayIndex(int lineNum, int charPos, Expression base, Expression index) {
        super(lineNum, charPos, null, null);
        this.index = index;
        this.base = base;
    }

    public Expression index() {
        return index;
    }

    public Expression base() {
        return base;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
