package ast;

import robusta.Token;

public class Subtraction extends BinaryExpression {

    public Subtraction(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos, lhs, operator, rhs);

        if (operator.kind() != Token.Kind.SUB) {
            throw new RuntimeException("Subtraction operator is not SUB: " + operator);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
