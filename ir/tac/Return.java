package ir.tac;

public class Return extends TAC{
    
    private Variable var;

    public Return (int id, Variable var) {
        super(id);
        this.var = var;
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
