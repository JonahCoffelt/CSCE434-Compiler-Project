package robusta;

import types.Type;

public class Symbol {

    private final Token token;
    private final Type type;

    public Symbol (Token token, Type type) {
        this.token = token;
        this.type = type;
    }

    public String name () {
        return token.lexeme();
    }
    public Type type () {
        return type;
    }

    public Token token () {
        return token;
    }

    @Override
    public String toString () {
        return name() + ":" + type;
    }
}