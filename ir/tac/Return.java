package ir.tac;

import java.util.List;

// return [value]
// the IR generator should jump to the function's single epilogue block
public class Return extends TAC {

    private Value value;

    public Return (int id, Value value) {
        super(id);
        this.value = value;
    }

    public Value value () {
        return value;
    }

    public void setValue (Value value) {
        this.value = value;
    }

    @Override
    public List<Value> uses () {
        return value == null ? List.of() : List.of(value);
    }

    @Override
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
        if (value != null) {
            value = f.apply(value);
        }
    }

    @Override
    protected String text () {
        return value == null ? name() : name() + " " + value;
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Return(id, value);
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
