package ir.tac;

// dest = left - right
public class Sub extends BinaryOp {

    public Sub (int id, Variable dest, Value left, Value right) {
        super(id, dest, left, right);
    }

    @Override
    public String name () {
        return "sub";
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Sub(id, dest, left(), right());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
