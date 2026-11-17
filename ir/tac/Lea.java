package ir.tac;

// load effective address - used for adding array loads to graph coloring
public class Lea extends UnaryOp {

    public Lea (int id, Variable dest, Value address) {
        super(id, dest, address);
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
