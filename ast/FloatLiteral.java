package ast;

import robusta.Token;

public class FloatLiteral extends Literal {

    public FloatLiteral(int lineNum, int charPos, Token token) {
        super(lineNum, charPos, token);

        if (token.kind() != Token.Kind.FLOAT_VAL) {
            throw new RuntimeException("FloatLiteral token is not FLOAT_VAL: " + token);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
