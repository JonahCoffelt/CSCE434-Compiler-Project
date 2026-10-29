package ir.tac;

// dest = left and right (bools are 0/1)
public class And extends BinaryOp {

    public And (int id, Variable dest, Value left, Value right) {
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
