package ir.cfg;

// To print basic block in Dot language
public class CFGPrinter implements CFGVisitor {

    private final StringBuilder sb = new StringBuilder();

    // TODO rework this, this is demo code
    @Override
    public void visit (BasicBlock block) {
        if (block.visited()) {
            return;
        }
        block.markVisited();
        sb.append("  bb").append(block.num()).append(" [shape=record, label=\"BB").append(block.num()).append("\"];\n");
        for (BasicBlock succ : block.successors()) {
            sb.append("  bb").append(block.num()).append(" -> bb").append(succ.num()).append(";\n");
            succ.accept(this);
        }
    }

    public String result () {
        return sb.toString();
    }
}
