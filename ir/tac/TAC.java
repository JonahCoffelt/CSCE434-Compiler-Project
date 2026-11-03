package ir.tac;

import java.util.List;

public abstract class TAC implements Visitable {

    private final int id; // instruction id

    private boolean eliminated; // if this instruction is not needed by any optimization,
                                // note: do not physically remove instructions

    protected TAC (int id) {
        this.id = id;
        this.eliminated = false;
    }

    // getters
    public int id () {
        return id;
    }

    public boolean isEliminated () {
        return eliminated;
    }

    public void eliminate () {
        eliminated = true;
    }

    // variable we write or null
    public Variable dest () {
        return null;
    }

    // what we read
    public List<Value> uses () {
        return List.of();
    }

    // replace each operand (SSA rename, copy/const prop)
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
    }

    // operator name as printed in the IR, e.g. "add"; override when it differs from the class name
    public String name () {
        return getClass().getSimpleName().toLowerCase();
    }

    // get instruction text without id
    protected String text () {
        return name();
    }

    @Override
    public String toString () {
        return id + ": " + text();
    }
}
