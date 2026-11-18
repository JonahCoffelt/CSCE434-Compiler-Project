package ir.tac;

// dest = operand
public class Move extends UnaryOp {

    public Move (int id, Variable dest, Value src) {
        super(id, dest, src);
    }

    @Override
    public String name () {
        return "move";
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Move(id, dest, operand());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
