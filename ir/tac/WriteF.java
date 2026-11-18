package ir.tac;

// writeF value: print float
public class WriteF extends Output {

    public WriteF (int id, Value value) {
        super(id, value);
    }

    @Override
    public String name () {
        return "writeF";
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new WriteF(id, value());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
