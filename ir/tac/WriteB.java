package ir.tac;

public class WriteB extends TAC {
    private final Value value;

    public WriteB(int id, Value value) {
        super(id);
        this.value = value;
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
    
}
