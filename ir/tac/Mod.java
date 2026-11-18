package ir.tac;

// dest = left % right
public class Mod extends BinaryOp {

    public Mod (int id, Variable dest, Value left, Value right) {
        super(id, dest, left, right);
    }

    @Override
    public String name () {
        return "mod";
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Mod(id, dest, left(), right());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
