package ast;

import robusta.Token;

public class Power extends BinaryExpression {

    public Power(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos, lhs, operator, rhs);

        if (operator.kind() != Token.Kind.POW) {
            throw new RuntimeException("Power operator is not POW: " + operator);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
