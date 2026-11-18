package ir.tac;

import java.util.ArrayList;
import java.util.List;
import robusta.Symbol;

// dest = call function(args)
// dest is null for void functions
// never eliminate: the function may have side effects
public class Call extends TAC {

    private final Symbol function;
    private final ValueList args;
    private Variable dest;
    private int numArgs = -1;

    public Call (int id, Variable dest, Symbol function, ValueList args) {
        super(id);
        this.dest = dest;
        this.function = function;
        this.args = args;
    }

    public Symbol function () {
        return function;
    }

    public ValueList args () {
        return args;
    }

    @Override
    public Variable dest () {
        return dest;
    }

    public void setDest (Variable dest) {
        this.dest = dest;
    }

    @Override
    public List<Value> uses () {
        List<Value> used = new ArrayList<>();
        for (Value v : args) {
            used.add(v);
        }
        return used;
    }

    @Override
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
        int i = 0;
        for (Value v : args) {
            args.set(i++, f.apply(v));
        }
    }

    @Override
    protected String text () {
        StringBuilder sb = new StringBuilder();
        if (dest != null) {
            sb.append(dest).append(" = ");
        }
        sb.append(name()).append(' ').append(function.name()).append('(');
        boolean first = true;
        for (Value v : args) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(v);
            first = false;
        }
        return sb.append(')').toString();
    }

    @Override
    public TAC copy (int id, Variable dest) {
        ValueList copiedArgs = new ValueList();
        for (Value v : args) {
            copiedArgs.add(v);
        }
        return new Call(id, dest, function, copiedArgs);
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }

    // helpers for moving args into separate push TAC
    public void clearArgs() {
        numArgs = args.size();
        args.clear(); 
    }

    public int argCount() {
        return numArgs >= 0 ? numArgs : args.size();
    }
}