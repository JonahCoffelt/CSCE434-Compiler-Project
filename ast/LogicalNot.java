package ast;

import robusta.Token;

public class LogicalNot extends UnaryExpression {

    public LogicalNot(int lineNum, int charPos, Expression expr, Token operator) {
        super(lineNum, charPos, expr, operator);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }

}
