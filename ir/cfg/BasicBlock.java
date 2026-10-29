package ir.cfg;

import ir.tac.Bra;
import ir.tac.Jump;
import ir.tac.TAC;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class BasicBlock extends Block implements Iterable<TAC> {

    // block number, unique
    private final int num; 
    private final List<TAC> instructions;

    private final List<BasicBlock> predecessors;
    private final List<BasicBlock> successors;

    // use CFG.newBlock() for unique id
    BasicBlock (int num) {
        this.num = num;
        this.instructions = new ArrayList<>();
        this.predecessors = new ArrayList<>();
        this.successors = new ArrayList<>();
    }

    // getters
    public int num () {
        return num;
    }

    // mutable
    public List<TAC> instructions () {
        return instructions;
    }

    public List<BasicBlock> predecessors () {
        return Collections.unmodifiableList(predecessors);
    }

    public List<BasicBlock> successors () {
        return Collections.unmodifiableList(successors);
    }

    // true if the block has no live instructions
    public boolean isEmpty () {
        return lastInstruction() == null;
    }

    // last instruction that has not been eliminated, or null
    public TAC lastInstruction () {
        for (int i = instructions.size() - 1; i >= 0; i--) {
            if (!instructions.get(i).isEliminated()) {
                return instructions.get(i);
            }
        }
        return null;
    }

    // the block a live jump at the end of this block goes to, or null
    public BasicBlock branchTarget () {
        return lastInstruction() instanceof Jump j ? j.target() : null;
    }

    // the successor reached without jumping, or null
    public BasicBlock fallThrough () {
        if (lastInstruction() instanceof Bra) {
            return null;
        }
        BasicBlock target = branchTarget();
        for (BasicBlock succ : successors) {
            if (succ != target) {
                return succ;
            }
        }
        return null;
    }

    // setters
    public void addTAC (TAC tac) {
        instructions.add(tac);
    }

    // adds the edge this -> successor on both ends
    public void addSuccessor (BasicBlock successor) {
        if (successors.contains(successor)) {
            return;
        }
        successors.add(successor);
        successor.predecessors.add(this);
    }

    // removes the edge this -> successor on both ends
    public void removeSuccessor (BasicBlock successor) {
        successors.remove(successor);
        successor.predecessors.remove(this);
    }

    // control
    @Override
    public Iterator<TAC> iterator () {
        return instructions.iterator();
    }

    @Override
    public void accept (CFGVisitor visitor) {
        visitor.visit(this);
    }

    // CFG.resetVisited() calls this on every block
    @Override
    public void resetVisited () {
        visited = false;
    }

    @Override
    public String toString () {
        return "BB" + num;
    }
}
