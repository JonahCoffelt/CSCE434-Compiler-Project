package ast;

import robusta.Token;

public class Addition extends BinaryExpression {

    public Addition(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos, lhs, operator, rhs);

        if (operator.kind() != Token.Kind.ADD) {
            throw new RuntimeException("Addition operator is not ADD: " + operator);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
