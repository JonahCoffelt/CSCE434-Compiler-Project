package ir.tac;

import ir.cfg.BasicBlock;

// any instruction that transfers control to a target block (Bra, Branch)
public abstract class Jump extends TAC {

    private BasicBlock target;

    protected Jump (int id, BasicBlock target) {
        super(id);
        this.target = target;
    }

    public BasicBlock target () {
        return target;
    }

    // constant folding and block merging can redirect a jump
    public void setTarget (BasicBlock target) {
        this.target = target;
    }

    protected String targetText () {
        return "BB" + target.num();
    }
}
