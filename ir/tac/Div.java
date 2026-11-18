package ir.tac;

// dest = left / right
public class Div extends BinaryOp {

    public Div (int id, Variable dest, Value left, Value right) {
        super(id, dest, left, right);
    }

    @Override
    public String name () {
        return "div";
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Div(id, dest, left(), right());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
