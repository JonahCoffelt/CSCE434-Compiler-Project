package ast;

import robusta.Token;

public class FloatLiteral extends Literal {

    public FloatLiteral(int lineNum, int charPos, Token token) {
        super(lineNum, charPos, token);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
