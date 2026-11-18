package ir.tac;

// dest = readB: read bool
public class ReadB extends Assign {

    public ReadB (int id, Variable dest) {
        super(id, dest);
    }

    @Override
    public String name () {
        return "readB";
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new ReadB(id, dest);
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
