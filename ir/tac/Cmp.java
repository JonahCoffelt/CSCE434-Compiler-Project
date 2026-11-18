package ir.tac;

// dest = -1 if left < right
// 0 if equal
// 1 if left > right
public class Cmp extends BinaryOp {

    public Cmp (int id, Variable dest, Value left, Value right) {
        super(id, dest, left, right);
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Cmp(id, dest, left(), right());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
