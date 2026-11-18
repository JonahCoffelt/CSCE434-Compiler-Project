package ir.tac;

// dest = base address (left) + byte offset (right); arrays only
public class Adda extends BinaryOp {

    public Adda (int id, Variable dest, Value base, Value offset) {
        super(id, dest, base, offset);
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Adda(id, dest, left(), right());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
