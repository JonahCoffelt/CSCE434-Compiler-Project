package ir.tac;

import java.util.List;

// write value to memory address
// never eliminate
public class Store extends TAC {

    private Value value;
    private Value address;

    public Store (int id, Value value, Value address) {
        super(id);
        this.value = value;
        this.address = address;
    }

    public Value value () {
        return value;
    }

    public Value address () {
        return address;
    }

    public void setValue (Value value) {
        this.value = value;
    }

    public void setAddress (Value address) {
        this.address = address;
    }

    @Override
    public List<Value> uses () {
        return List.of(value, address);
    }

    @Override
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
        value = f.apply(value);
        address = f.apply(address);
    }

    @Override
    protected String text () {
        return name() + " " + value + " " + address;
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Store(id, value(), address());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
