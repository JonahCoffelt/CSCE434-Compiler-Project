package ir.tac;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public abstract class TAC implements Visitable {

    private final int id; // instruction id

    private boolean eliminated; // NOTE: do not remove instructions

    private HashSet<ExpressionKey> availableIn;
    private HashSet<TAC> reachingDef;
    private HashSet<Variable> liveOut;
    private HashSet<Variable> liveIn;

    protected TAC (int id) {
        this.id = id;
        this.eliminated = false;
        this.availableIn = new HashSet<>();
        this.liveOut = new HashSet<>();
        this.liveIn = new HashSet<>();
        this.reachingDef = new HashSet<>();
    }

    // getters
    public int id () {
        return id;
    }

    public boolean isEliminated () {
        return eliminated;
    }

    public Set<ExpressionKey> availableIn () {
        return Collections.unmodifiableSet(availableIn);
    }

    public Set<Variable> liveOut () {
        return Collections.unmodifiableSet(liveOut);
    }

    public Set<Variable> liveIn () {
        return Collections.unmodifiableSet(liveIn);
    }

    public Set<TAC> reachingDef() {
        return Collections.unmodifiableSet(reachingDef);
    }

    // setters
    public void eliminate () {
        eliminated = true;
    }

    // setters
    public void setAvailableIn (Set<ExpressionKey> availableIn) {
        this.availableIn = new HashSet<>(availableIn);
    }

    public void setLiveOut (Set<Variable> liveOut) {
        this.liveOut = new HashSet<>(liveOut);
    }

    public void setLiveIn (Set<Variable> liveIn) {
        this.liveIn = new HashSet<>(liveIn);
    }

    public void setReachingDef (Set<TAC> reachingDef) {
        this.reachingDef = new HashSet<>(reachingDef);
    }

    // same operation and operands, but a new id and dest (dest is ignored if the TAC has none)
    public abstract TAC copy (int id, Variable dest);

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
