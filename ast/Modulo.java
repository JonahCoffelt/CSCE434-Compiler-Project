package ast;

import robusta.Token;

public class Modulo extends BinaryExpression {

    public Modulo(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos, lhs, operator, rhs);

        if (operator.kind() != Token.Kind.MOD) {
            throw new RuntimeException("Modulo operator is not MOD: " + operator);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
