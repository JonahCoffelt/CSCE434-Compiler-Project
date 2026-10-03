package ast;

import robusta.Token;

public class LogicalAnd extends BinaryExpression {

    public LogicalAnd(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos, lhs, operator, rhs);

        if (operator.kind() != Token.Kind.AND) {
            throw new RuntimeException("LogicalAnd operator is not AND: " + operator);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
