package ir.tac;

import robusta.Symbol;

public class Variable implements Value, Comparable<Variable> {

    private final Symbol sym;

    // for SSA
    private int def;

    public Variable (Symbol sym) {
        this.sym = sym;
        this.def = -1;
    }

    @Override
    public types.Type type() {
        return sym.type();
    }

    public Symbol symbol() {
        return sym;
    }

    public int def() {
        return def;
    }

    public void setDef(int def) {
        this.def = def;
    }

    // order by name then by SSA def
    @Override
    public int compareTo(Variable other) {
        int cmp = sym.name().compareTo(other.sym.name());
        return cmp != 0 ? cmp : Integer.compare(def, other.def);
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }

    // same symbol object and same SSA def
    @Override
    public boolean equals (Object o) {
        return o instanceof Variable v && v.sym == sym && v.def == def;
    }

    @Override
    public int hashCode () {
        return 31 * System.identityHashCode(sym) + def;
    }

    // "x", or "x_5" once SSA has assigned a definition
    @Override
    public String toString () {
        return def < 0 ? sym.name() : sym.name() + "_" + def;
    }
}
