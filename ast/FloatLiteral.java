package ast;

public class FloatLiteral extends Expression {

    private final float value;

    public FloatLiteral(int lineNum, int charPos, float value) {
        super(lineNum, charPos, null, null);
        this.value = value;
    }
    
    public double value() {
        return value;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
