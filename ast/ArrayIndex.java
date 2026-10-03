package ast;

public class ArrayIndex extends Node {
    private Expression index;

    public ArrayIndex(int lineNum, int charPos, Expression index) {
        super(lineNum, charPos);
        this.index = index;
    }

    public Expression getIndex() {
        return index;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
