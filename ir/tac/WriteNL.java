package ir.tac;

// writeNL: print newline
// never eliminate
public class WriteNL extends TAC {

    public WriteNL (int id) {
        super(id);
    }

    @Override
    public String name () {
        return "writeNL";
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new WriteNL(id);
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
