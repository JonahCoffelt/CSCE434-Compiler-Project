package ast;

import robusta.Token;

public class Multiplication extends BinaryExpression {

    public Multiplication(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos, lhs, operator, rhs);

        if (operator.kind() != Token.Kind.MUL) {
            throw new RuntimeException("Multiplication operator is not MUL: " + operator);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
