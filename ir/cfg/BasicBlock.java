package ir.cfg;

import ir.tac.TAC;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class BasicBlock extends Block implements Iterable<TAC> {

    private int num; // block number;
    private List<TAC> instructions;


    private List<BasicBlock> predecessors;
    private List<BasicBlock> successors;
    
    public BasicBlock (int num) {
        this.num = num;
        this.instructions = new ArrayList<>();
        this.predecessors = new ArrayList<>();
        this.successors = new ArrayList<>();
    }

    public int num () {
        return num;
    }

    public List<BasicBlock> successors () {
        return successors;
    }

    @Override
    public Iterator<TAC> iterator() {
        return instructions.iterator();
    }

    @Override
    public void accept (CFGVisitor visitor) {
        visitor.visit(this);
    }

    @Override
    public void resetVisited () {
        if (!visited) {
            return;
        }
        visited = false;
        for (BasicBlock succ : successors) {
            succ.resetVisited();
        }
    }
}
