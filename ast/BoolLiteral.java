package ast;

import robusta.Token;

public class BoolLiteral extends Literal {

    public BoolLiteral(int lineNum, int charPos, Token token) {
        super(lineNum, charPos, token);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
