package ir.tac;

import java.util.List;

// dest = operator operand
public abstract class UnaryOp extends Assign {

    private Value operand;

    protected UnaryOp (int id, Variable dest, Value operand) {
        super(id, dest);
        this.operand = operand;
    }

    // getters
    public Value operand() {
        return operand;
    }

    // setters
    public void setOperand(Value operand) {
        this.operand = operand;
    }

    @Override
    public List<Value> uses() {
        return List.of(operand);
    }

    @Override
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
        operand = f.apply(operand);
    }

    @Override
    protected String text() {
        return dest() + " = " + name() + " " + operand;
    }
}
