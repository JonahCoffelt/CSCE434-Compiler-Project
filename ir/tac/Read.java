package ir.tac;

// dest = read int from input (readInt())
// never eliminate: it consumes input even if dest is unused
public class Read extends Assign {
    public Read (int id, Variable dest) {
        super(id, dest);
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Read(id, dest);
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
