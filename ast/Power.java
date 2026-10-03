package ast;

public class Power extends Expression {

    public Power(int lineNum, int charPos, Expression lhs, Expression rhs) {
        super(lineNum, charPos, lhs, rhs);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
