package ast;

public class FloatLiteral extends Literal {

    private final float value;

    public FloatLiteral(int lineNum, int charPos, float value) {
        super(lineNum, charPos);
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
