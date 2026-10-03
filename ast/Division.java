package ast;

import robusta.Token;

public class Division extends BinaryExpression {

    public Division(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos, lhs, operator, rhs);

        if (operator.kind() != Token.Kind.DIV) {
            throw new RuntimeException("Division operator is not DIV: " + operator);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
