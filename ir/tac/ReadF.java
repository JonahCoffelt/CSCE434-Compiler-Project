package ir.tac;

// dest = readF: read float
public class ReadF extends Assign {

    public ReadF (int id, Variable dest) {
        super(id, dest);
    }

    @Override
    public String name () {
        return "readF";
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new ReadF(id, dest);
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
