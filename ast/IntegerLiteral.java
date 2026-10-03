package ast;

import robusta.Token;

public class IntegerLiteral extends Literal {

    public IntegerLiteral(int lineNum, int charPos, Token token) {
        super(lineNum, charPos, token);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
