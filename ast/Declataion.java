package ast;

import robusta.Symbol;

public abstract class Declataion extends Node {

    private final Symbol symbol;

    protected Declataion(int lineNum, int charPos, Symbol symbol) {
        super(lineNum, charPos);
        this.symbol = symbol;
    }

    public Symbol symbol() {
        return symbol;
    }
}
