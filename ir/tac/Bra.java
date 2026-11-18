package ir.tac;

import ir.cfg.BasicBlock;

// bra target: always jump to target
// DLX has no plain jump - codegen can emit BEQ R0 offset (R0 is always 0).
// Avoid BSR, it overwrites R31 (the return address).
public class Bra extends Jump {

    public Bra (int id, BasicBlock target) {
        super(id, target);
    }

    @Override
    protected String text () {
        return name() + " " + targetText();
    }

    @Override
    public TAC copy (int id, Variable dest) {
        return new Bra(id, target());
    }

    @Override
    public void accept (TACVisitor visitor) {
        visitor.visit(this);
    }
}
