package ir.tac;

public class Phi extends Assign {
    private final Variable a;
    private final Variable b;

    public Phi(int id, Variable dest, Variable a, Variable b) {
        super(id, dest);
        this.a = a;
        this.b = b;
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
}
