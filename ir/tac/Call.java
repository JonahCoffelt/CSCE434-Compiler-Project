package ir.tac;

import robusta.Symbol;

public class Call extends TAC{
    
    private Symbol function;
    private ValueList args;

    public Call (int id, Symbol function, ValueList args) {
        super(id);
        this.function = function;
        this.args = args;
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
