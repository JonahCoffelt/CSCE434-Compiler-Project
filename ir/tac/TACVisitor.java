package ir.tac;

public interface TACVisitor {

    // values
    public void visit (Variable v);
    public void visit (Literal l);
    public void visit (ValueList l);

    // instructions
    public void visit (Add a);
    public void visit (Call c);
    public void visit (Return r);
}
