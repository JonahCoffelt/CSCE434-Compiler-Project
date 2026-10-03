package ast;

import robusta.Token;

public abstract class Literal extends Expression {

    private final Token token;

    public Literal(int lineNum, int charPos, Token token) {
        super(lineNum, charPos);
        this.token = token;
    }

    public Token token() {
        return token;
    }
}
