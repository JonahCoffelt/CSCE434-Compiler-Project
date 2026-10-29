package ir.tac;

import robusta.Symbol;

public class Variable implements Value {

    private Symbol sym;

    // for SSA
    private int def;

    public Variable (Symbol sym) {
        this.sym = sym;
        this.def = -1;
    }

    public int def() {
        return def;
    }

    public void setDef(int def) {
        this.def = def;
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
