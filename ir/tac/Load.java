package ir.tac;

// dest = load address
public class Load extends UnaryOp {

    public Load (int id, Variable dest, Value address) {
        super(id, dest, address);
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Load(id, dest, operand());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
