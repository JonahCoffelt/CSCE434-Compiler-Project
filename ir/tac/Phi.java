package ir.tac;

import java.util.List;

// dest = phi left right
public class Phi extends Assign {

    private Value left;
    private Value right;

    public Phi (int id, Variable dest, Value left, Value right) {
        super(id, dest);
        this.left = left;
        this.right = right;
    }

    public Value left () {
        return left;
    }

    public Value right () {
        return right;
    }

    public void setLeft (Value left) {
        this.left = left;
    }

    public void setRight (Value right) {
        this.right = right;
    }

    @Override
    public List<Value> uses () {
        return List.of(left, right);
    }

    @Override
    protected String text () {
        return super.text() + " " + left + " " + right;
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
