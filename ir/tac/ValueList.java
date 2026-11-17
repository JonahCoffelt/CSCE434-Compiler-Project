package ir.tac;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ValueList implements Visitable, Iterable<Value> {

    private final List<Value> values = new ArrayList<>();

    public void add (Value v) {
        values.add(v);
    }

    public void set (int i, Value v) {
        values.set(i, v);
    }

    @Override
    public Iterator<Value> iterator () {
        return values.iterator();
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }

    // list helpers
    public int size() {
        return values.size();
    }

    public void clear() {
        values.clear();
    }
}
