package ir.tac;

import java.util.Objects;


public final class ExpressionKey {

    private final String op;
    private final Value left;
    private final Value right;

    // commutative operands are sorted so a+b and b+a give the same key
    public ExpressionKey (BinaryOp instr) {
        Value l = instr.left();
        Value r = instr.right();
        if (instr.isCommutative() && l.toString().compareTo(r.toString()) > 0) {
            Value tmp = l;
            l = r;
            r = tmp;
        }
        this.op = instr.name();
        this.left = l;
        this.right = r;
    }

    // getters
    public String op () {
        return op;
    }

    public Value left () {
        return left;
    }

    public Value right () {
        return right;
    }

    @Override
    public boolean equals (Object o) {
        return o instanceof ExpressionKey k
            && op.equals(k.op) && left.equals(k.left) && right.equals(k.right);
    }

    @Override
    public int hashCode () {
        return Objects.hash(op, left, right);
    }

    @Override
    public String toString () {
        return op + " " + left + " " + right;
    }
}
