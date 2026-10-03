package ast;

public class IntegerLiteral extends Expression {

    private final int value;

    public IntegerLiteral(int lineNum, int charPos, int value) {
        super(lineNum, charPos, null, null);
        this.value = value;
    }

    public int value() {
        return value;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
