package ir.tac;

import java.util.List;

// print one value
// never eliminate: output is a side effect
public abstract class Output extends TAC {

    private Value value;

    protected Output (int id, Value value) {
        super(id);
        this.value = value;
    }

    public Value value () {
        return value;
    }

    // constant and copy propagation replace the operand in place
    public void setValue (Value value) {
        this.value = value;
    }

    @Override
    public List<Value> uses () {
        return List.of(value);
    }

    @Override
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
        value = f.apply(value);
    }

    @Override
    protected String text () {
        return name() + " " + value;
    }
}
