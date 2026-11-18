package ir.tac;

public class End extends TAC {
    public End(int id) {
        super(id);
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new End(id);
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
    
}
