package ast;

public class BoolLiteral extends Expression {

    private final boolean value;

    public BoolLiteral(int lineNum, int charPos, boolean value) {
        super(lineNum, charPos, null, null);
        this.value = value;
    }

    public boolean value() {
        return value;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
