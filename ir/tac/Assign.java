package ir.tac;

public abstract class Assign extends TAC {

    private final Variable dest; // lhs

    protected Assign (int id, Variable dest) {
        super(id);
        this.dest = dest;
    }

    @Override
    public Variable dest () {
        return dest;
    }

    // "dest = name"; BinaryOp and UnaryOp append their operands
    @Override
    protected String text () {
        return dest + " = " + name();
    }
}
