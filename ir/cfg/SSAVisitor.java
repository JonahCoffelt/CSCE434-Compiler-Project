package ir.cfg;

public class SSAVisitor implements CFGVisitor {

    @Override
    public void visit(BasicBlock block) {
        // base case
        if (block.visited()) {
            return;
        }
        block.markVisited();

        // edges
        for (BasicBlock succ : block.successors()) {
            succ.accept(this);
        }
    }
}