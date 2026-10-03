package ast;

import robusta.Token;

public class LogicalOr extends BinaryExpression {

    public LogicalOr(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos, lhs, operator, rhs);

        if (operator.kind() != Token.Kind.OR) {
            throw new RuntimeException("LogicalOr operator is not OR: " + operator);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
