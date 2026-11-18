package ir.tac;

import java.util.List;

public class Arrcpy extends TAC {

    private Value dest;
    private Value src;
    private Value count;

    public Arrcpy (int id, Value dest, Value src, Value count) {
        super(id);
        this.dest = dest;
        this.src = src;
        this.count = count;
    }

    public Value destArray () {
        return dest;
    }

    public Value srcArray () {
        return src;
    }

    public Value count () {
        return count;
    }

    public void setCount (Value count) {
        this.count = count;
    }

    @Override
    public List<Value> uses () {
        return List.of(dest, src, count);
    }

    @Override
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
        dest = f.apply(dest);
        src = f.apply(src);
        count = f.apply(count);
    }

    @Override
    protected String text () {
        return name() + " " + dest + " " + src + " " + count;
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Arrcpy(id, this.dest, src, count);
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
