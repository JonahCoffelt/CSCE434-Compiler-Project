package ir.tac;

import robusta.Symbol;

public class Variable implements Value {

    private Symbol sym;

    public Variable (Symbol sym) {
        this.sym = sym;
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
