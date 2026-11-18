package ir.tac;

import java.util.List;

// moved push into tac so we can color the registers used to push to the stack
public class Push extends TAC {
    
    private Value value;

    public Push (int id, Value value) {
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
        return List.of(value);
    }

    @Override
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
        value = f.apply(value);
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Push(id, value());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public String text () {
        return "push " + value.toString();
    }
}
