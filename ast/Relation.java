package ast;

public class Relation extends BinaryExpression {

    public Relation(int lineNum, int charPos, Expression lhs, Expression rhs) {
        super(lineNum, charPos, lhs, rhs);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
