package ir.tac;

import java.util.ArrayList;
import java.util.List;

// dest = phi arg0 arg1 ...  (one arg per predecessor)
public class Phi extends Assign {

    private final List<Value> args;

    public Phi (int id, Variable dest, List<Value> args) {
        super(id, dest);
        this.args = new ArrayList<>(args);
    }

    public Phi (int id, Variable dest, int arity) {
        super(id, dest);
        this.args = new ArrayList<>(arity);
        for (int i = 0; i < arity; i++) {
            this.args.add(dest);
        }
    }

    public List<Value> args () {
        return args;
    }

    public Value arg (int i) {
        return args.get(i);
    }

    public void setArg (int i, Value value) {
        args.set(i, value);
    }

    public void addArg (Value value) {
        args.add(value);
    }

    @Override
    public List<Value> uses () {
        return new ArrayList<>(args);
    }

    @Override
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
        for (int i = 0; i < args.size(); i++) {
            args.set(i, f.apply(args.get(i)));
        }
    }

    @Override
    protected String text () {
        StringBuilder sb = new StringBuilder(super.text());
        for (Value arg : args) {
            sb.append(' ').append(arg);
        }
        return sb.toString();
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Phi(id, dest, new java.util.ArrayList<>(args));
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
