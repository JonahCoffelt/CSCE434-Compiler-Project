package ir.tac;

public class End extends TAC {
    public End(int id) {
        super(id);
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
    
}
