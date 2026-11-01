package ir.cfg;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import robusta.Symbol;

// Control flow graph for one function
public class CFG implements Iterable<BasicBlock> {

    private final CFGForest forest;
    private final Symbol function;
    private final List<Symbol> params; // formal parameters
    private final boolean isMain;

    private final List<BasicBlock> blocks; // every block, in creation order
    private final BasicBlock entry;
    private BasicBlock exit; // the single epilogue block that every return jumps to

    // create CFGs with CFGForest.newMain / newFunction
    CFG (CFGForest forest, Symbol function, List<Symbol> params, boolean isMain) {
        this.forest = forest;
        this.function = function;
        this.params = params;
        this.isMain = isMain;
        this.blocks = new ArrayList<>();
        this.entry = newBlock();
        this.exit = null;
    }

    // getters
    public Symbol function () {
        return function;
    }

    public String name () {
        return function.name();
    }

    public List<Symbol> params () {
        return Collections.unmodifiableList(params);
    }

    public boolean isMain () {
        return isMain;
    }

    public BasicBlock entry () {
        return entry;
    }

    public BasicBlock exit () {
        return exit;
    }

    public List<BasicBlock> blocks () {
        return Collections.unmodifiableList(blocks);
    }

    // setters
    public void setExit (BasicBlock exit) {
        this.exit = exit;
    }

    // creates an empty block with a program-wide unique number and adds it to this CFG
    public BasicBlock newBlock () {
        BasicBlock block = new BasicBlock(forest.nextBlockNum());
        blocks.add(block);
        return block;
    }

    // disconnects a block and drops it
    public void removeBlock (BasicBlock block) {
        if (block == entry) {
            throw new IllegalArgumentException("cannot remove the entry block");
        }
        for (BasicBlock succ : new ArrayList<>(block.successors())) {
            block.removeSuccessor(succ);
        }
        for (BasicBlock pred : new ArrayList<>(block.predecessors())) {
            pred.removeSuccessor(block);
        }
        blocks.remove(block);
        if (exit == block) {
            exit = null;
        }
    }

    public void resetVisited () {
        for (BasicBlock block : blocks) {
            block.resetVisited();
        }
    }

    @Override
    public Iterator<BasicBlock> iterator () {
        return blocks().iterator();
    }

    // body of a Dot "subgraph cluster" for this function
    String dotBody () {
        CFGPrinter printer = new CFGPrinter();
        entry.accept(printer);
        resetVisited();
        return printer.result();
    }
}
