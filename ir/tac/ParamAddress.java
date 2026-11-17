package ir.tac;

import robusta.Symbol;

public class ParamAddress implements Value {
    
    private final Symbol sym;
    private final int index;

    public ParamAddress (Symbol sym, int index) {
        this.sym = sym;
        this.index = index;
    }

    public Symbol symbol () {
        return sym;
    }

    public int index () {
        return index;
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
        return o instanceof ParamAddress l && l.sym == sym;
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
