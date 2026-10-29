package ir.tac;

// dest = left or right (bools are 0/1)
public class Or extends BinaryOp {

    public Or (int id, Variable dest, Value left, Value right) {
        super(id, dest, left, right);
    }

    @Override
    public boolean isCommutative () {
        return true;
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
