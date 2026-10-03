package ast;

import robusta.Token;

public class IntegerLiteral extends Literal {

    public IntegerLiteral(int lineNum, int charPos, Token token) {
        super(lineNum, charPos, token);

        if (token.kind() != Token.Kind.INT) {
            throw new RuntimeException("IntegerLiteral token is not INT: " + token);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
