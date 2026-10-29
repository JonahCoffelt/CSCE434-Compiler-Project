package ir.tac;

// writeB value: print bool
public class WriteB extends Output {

    public WriteB (int id, Value value) {
        super(id, value);
    }

    @Override
    public String name () {
        return "writeB";
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
