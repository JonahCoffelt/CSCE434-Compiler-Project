package ir.tac;

// dest = left ^ right
public class Pow extends BinaryOp {

    public Pow (int id, Variable dest, Value left, Value right) {
        super(id, dest, left, right);
    }

    @Override
    public String name () {
        return "pow";
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
