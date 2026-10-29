package ir.tac;

public class ReadB extends Assign {
    public ReadB(int id, Variable dest) {
        super(id, dest);
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
}
