package ir.cfg;

import ir.tac.Assign;
import ir.tac.Bra;
import ir.tac.Jump;
import ir.tac.TAC;
import ir.tac.Variable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class BasicBlock extends Block implements Iterable<TAC> {

    // block number, unique
    private final int num; 
    private final List<TAC> instructions;

    private final List<BasicBlock> predecessors;
    private final List<BasicBlock> successors;
    private HashSet<BasicBlock> dominatees;
    private HashSet<BasicBlock> dominanceFrontier;
    private HashSet<Variable> variableDefs;


    // use CFG.newBlock() for unique id
    BasicBlock (int num) {
        this.num = num;
        this.instructions = new ArrayList<>();
        this.predecessors = new ArrayList<>();
        this.successors = new ArrayList<>();
        this.dominatees = new HashSet<>();
        this.dominanceFrontier = new HashSet<>();
        this.variableDefs = new HashSet<>();
    }

    // getters
    public int num () {
        return num;
    }

    public Set<BasicBlock> dominatees () {
        return Collections.unmodifiableSet(dominatees);
    }

    public Set<BasicBlock> dominanceFrontier () {
        return Collections.unmodifiableSet(dominanceFrontier);
    }

    public Set<Variable> variableDefs () {
        return Collections.unmodifiableSet(variableDefs);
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

    public void setDominatees (Set<BasicBlock> dominatees) {
        this.dominatees = new HashSet<>(dominatees);
    }

    public void setDominanceFrontier (Set<BasicBlock> dominanceFrontier) {
        this.dominanceFrontier = new HashSet<>(dominanceFrontier);
    }

    public void addDominatee (BasicBlock dominatee) {
        dominatees.add(dominatee);
    }

    public void removeDominatee (BasicBlock dominatee) {
        dominatees.remove(dominatee);
    }

    public void clearDominatees () {
        dominatees.clear();
    }

    public void computeVariableDefs () {
        variableDefs.clear();
        for (TAC tac : instructions) {
            if (tac instanceof Assign assignment) {
                variableDefs.add(assignment.dest());
            }
        }
    }

    // adds the edge this -> successor on both ends
    public void addSuccessor (BasicBlock successor) {
        if (successors.contains(successor)) {
            return;
        }
        successors.add(successor);
        successor.predecessors.add(this);
    }

    // replaces oldPred with newPred in place (keeps phi arg positions)
    void replacePredecessor (BasicBlock oldPred, BasicBlock newPred) {
        predecessors.set(predecessors.indexOf(oldPred), newPred);
        newPred.successors.add(this);
    }

    // turns the edge this -> succ into this -> mid -> succ
    // positions are kept in place, so succ's phi arg j still matches predecessor j
    void splitEdge (BasicBlock succ, BasicBlock mid) {
        successors.set(successors.indexOf(succ), mid);
        mid.predecessors.add(this);
        mid.successors.add(succ);
        succ.predecessors.set(succ.predecessors.indexOf(this), mid);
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
