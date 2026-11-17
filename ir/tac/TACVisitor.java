package ir.tac;

public interface TACVisitor {

    // values
    public void visit (Variable v);
    public void visit (Literal l);
    public void visit (ValueList l);
    public void visit (GlobalAddress g);
    public void visit (LocalAddress l);
    public void visit (ParamAddress p);

    // instructions
    public void visit (Add a);
    public void visit (Sub s);
    public void visit (Mul m);
    public void visit (Div d);
    public void visit (Mod m);
    public void visit (Pow p);
    public void visit (And a);
    public void visit (Or o);
    public void visit (Cmp c);
    public void visit (Adda a);
    public void visit (Move m);
    public void visit (Not n);
    public void visit (Load l);
    public void visit (Lea l);
    public void visit (Read r);
    public void visit (ReadB r);
    public void visit (ReadF r);
    public void visit (Phi p);
    public void visit (Call c);
    public void visit (Return r);
    public void visit (Store s);
    public void visit (Arrcpy a);
    public void visit (Write w);
    public void visit (WriteB w);
    public void visit (WriteF w);
    public void visit (WriteNL w);
    public void visit (Push p);
    public void visit (Bra b);
    public void visit (Branch b);
    public void visit (End e);
}
