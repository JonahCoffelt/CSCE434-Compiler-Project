package ir.tac;

// dest = not operand (bools are 0/1)
public class Not extends UnaryOp {

    public Not (int id, Variable dest, Value operand) {
        super(id, dest, operand);
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
