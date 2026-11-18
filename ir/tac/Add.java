package ir.tac;

// dest = left + right
public class Add extends BinaryOp {

    public Add (int id, Variable dest, Value left, Value right) {
        super(id, dest, left, right);
    }

    @Override
    public String name () {
        return "add";
    }

    @Override
    public boolean isCommutative () {
        return true;
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Add(id, dest, left(), right());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
