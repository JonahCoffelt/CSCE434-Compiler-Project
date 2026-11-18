package ir.tac;

// write value: print int
public class Write extends Output {

    public Write (int id, Value value) {
        super(id, value);
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Write(id, value());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
