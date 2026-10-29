package ir.tac;

public class WriteF extends TAC {
    private final Value value;

    public WriteF(int id, Value value) {
        super(id);
        this.value = value;
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
    
}
