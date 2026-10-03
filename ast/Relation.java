package ast;

import robusta.Token;

public class Relation extends BinaryExpression {

    public Relation(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos, lhs, operator, rhs);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
