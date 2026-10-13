package ast;

import robusta.Token;

public class LogicalNot extends UnaryExpression {

    public LogicalNot(int lineNum, int charPos, Expression expr, Token operator) {
        super(lineNum, charPos, expr, operator);

        // should we remove this? 
        if (operator.kind() != Token.Kind.NOT) {
            throw new RuntimeException("LogicalNot operator is not NOT: " + operator);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }

}
