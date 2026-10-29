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
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
