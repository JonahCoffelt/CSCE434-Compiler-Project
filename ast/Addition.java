package ast;

public class Addition extends BinaryExpression {

    public Addition(int lineNum, int charPos, Expression lhs, Expression rhs) {
        super(lineNum, charPos, lhs, rhs);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
