package ir.tac;

import ir.cfg.BasicBlock;
import java.util.List;

// bXX value target: jump to target if value (compared against 0) satisfies cond,
// otherwise fall through to the block's other successor.
// value is usually a Cmp result (-1/0/1), but a bool (0/1) works directly with EQ/NE.
public class Branch extends Jump {

    // matches DLX: each branch tests one register against 0
    public enum Cond {
        EQ("beq"), 
        NE("bne"),
        LT("blt"), 
        LE("ble"), 
        GT("bgt"), 
        GE("bge");

        private final String name;

        Cond (String name) {
            this.name = name;
        }

        public String opName () {
            return name;
        }

        // the opposite condition, e.g. to jump to the else-block when "x < y" is false
        public Cond negate () {
            return switch (this) {
                case EQ -> NE;
                case NE -> EQ;
                case LT -> GE;
                case GE -> LT;
                case GT -> LE;
                case LE -> GT;
            };
        }

        // whether the branch is taken for a known value (constant folding)
        public boolean test (int value) {
            return switch (this) {
                case EQ -> value == 0;
                case NE -> value != 0;
                case LT -> value < 0;
                case LE -> value <= 0;
                case GT -> value > 0;
                case GE -> value >= 0;
            };
        }
    }

    private Cond cond;
    private Value value;

    public Branch (int id, Cond cond, Value value, BasicBlock target) {
        super(id, target);
        this.cond = cond;
        this.value = value;
    }

    public Cond cond () {
        return cond;
    }

    public Value value () {
        return value;
    }

    public void setCond (Cond cond) {
        this.cond = cond;
    }

    // constant and copy propagation replace the operand in place
    public void setValue (Value value) {
        this.value = value;
    }

    @Override
    public String name () {
        return cond.opName();
    }

    @Override
    public List<Value> uses () {
        return List.of(value);
    }

    @Override
    public void replaceUses (java.util.function.UnaryOperator<Value> f) {
        value = f.apply(value);
    }

    @Override
    protected String text () {
        return name() + " " + value + " " + targetText();
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Branch(id, cond, value, target());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
