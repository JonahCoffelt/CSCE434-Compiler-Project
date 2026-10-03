package ast;

import robusta.Token;

public class BoolLiteral extends Literal {

    public BoolLiteral(int lineNum, int charPos, Token token) {
        super(lineNum, charPos, token);

        if (token.kind() != Token.Kind.TRUE && token.kind() != Token.Kind.FALSE) {
            throw new RuntimeException("BoolLiteral token is not TRUE or FALSE: " + token);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
