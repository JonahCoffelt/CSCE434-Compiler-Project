package ast;

public class BoolLiteral extends Literal {

    private final boolean value;

    public BoolLiteral(int lineNum, int charPos, boolean value) {
        super(lineNum, charPos);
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
