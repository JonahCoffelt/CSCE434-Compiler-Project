package ir.tac;

// dest = left * right
public class Mul extends BinaryOp {

    public Mul (int id, Variable dest, Value left, Value right) {
        super(id, dest, left, right);
    }

    @Override
    public String name () {
        return "mul";
    }

    @Override
    public boolean isCommutative () {
        return true;
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Mul(id, dest, left(), right());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
