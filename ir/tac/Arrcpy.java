package ir.tac;

public class Arrcpy extends TAC {
    private final Variable dest;
    private final Variable src;
    private final int size;

    public Arrcpy(int id, Variable dest, Variable src, int size) {
        super(id);
        this.dest = dest;
        this.src = src;
        this.size = size;
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
}
