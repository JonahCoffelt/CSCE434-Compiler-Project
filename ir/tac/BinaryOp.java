package ir.tac;

import java.util.List;

// dest = left OP right
public abstract class BinaryOp extends Assign {

    private Value left;  // operand_1
    private Value right; // operand_2

    protected BinaryOp (int id, Variable dest, Value left, Value right) {
        super(id, dest);
        this.left = left;
        this.right = right;
    }

    // getters
    public Value left() {
        return left;
    }

    public Value right() {
        return right;
    }

    // setters
    public void setLeft(Value left) {
        this.left = left;
    }

    public void setRight(Value right) {
        this.right = right;
    }

    // may be good for CSE
    public boolean isCommutative() {
        return false;
    }

    @Override
    public List<Value> uses() {
        return List.of(left, right);
    }

    @Override
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
        left = f.apply(left);
        right = f.apply(right);
    }

    @Override
    protected String text() {
        return dest() + " = " + name() + " " + left + " " + right;
    }
}
