package ir.tac;

public class Store extends TAC {
    private final Variable dest;
    private final Value value;

    public Store(int id, Variable dest, Value value) {
        super(id);
        this.dest = dest;
        this.value = value;
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
}
