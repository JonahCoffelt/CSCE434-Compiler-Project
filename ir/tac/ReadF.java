package ir.tac;

public class ReadF extends Assign {
    public ReadF(int id, Variable dest) {
        super(id, dest);
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
}
