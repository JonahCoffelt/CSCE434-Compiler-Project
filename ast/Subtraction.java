package ast;

public class Subtraction extends Expression {

    public Subtraction(int lineNum, int charPos, Expression lhs, Expression rhs) {
        super(lineNum, charPos, lhs, rhs);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
