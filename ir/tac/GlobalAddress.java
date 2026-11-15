package ir.tac;

import robusta.Symbol;

// shared global reference so we can assign mem address to SSAed variables
public class GlobalAddress implements Value {

    private final Symbol sym;

    public GlobalAddress (Symbol sym) {
        this.sym = sym;
    }

    public Symbol symbol () {
        return sym;
    }

    @Override
    public types.Type type () {
        return sym.type();
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public boolean equals (Object o) {
        return o instanceof GlobalAddress g && g.sym == sym;
    }

    @Override
    public int hashCode () {
        return System.identityHashCode(sym);
    }

    @Override
    public String toString () {
        return "&" + sym.name();
    }
}
