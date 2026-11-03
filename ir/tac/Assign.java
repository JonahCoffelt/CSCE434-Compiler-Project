package ir.tac;

public abstract class Assign extends TAC {

    private Variable dest; // lhs

    protected Assign (int id, Variable dest) {
        super(id);
        this.dest = dest;
    }

    @Override
    public Variable dest () {
        return dest;
    }

    public void setDest (Variable dest) {
        this.dest = dest;
    }

    // "dest = name"; BinaryOp and UnaryOp append their operands
    @Override
    protected String text () {
        return dest + " = " + name();
    }
}
