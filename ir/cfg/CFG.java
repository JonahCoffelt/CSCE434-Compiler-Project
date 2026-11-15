package ir.cfg;

import ir.tac.Assign;
import ir.tac.Call;
import ir.tac.Jump;
import ir.tac.Load;
import ir.tac.Move;
import ir.tac.Phi;
import ir.tac.Store;
import ir.tac.TAC;
import ir.tac.Value;
import ir.tac.Variable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Set;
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
    public CFGForest forest () {
        return forest;
    }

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

    // drop blocks not reachable from entry (dummy blocks after return, etc.)
    public void pruneUnreachable () {
        HashSet<BasicBlock> reach = new HashSet<>();
        ArrayDeque<BasicBlock> work = new ArrayDeque<>();
        work.add(entry);
        while (!work.isEmpty()) {
            BasicBlock block = work.remove();
            if (!reach.add(block)) {
                continue;
            }
            work.addAll(block.successors());
        }
        for (BasicBlock block : new ArrayList<>(blocks)) {
            if (!reach.contains(block)) {
                removeBlock(block);
            }
        }
    }

    public void computeDominators () {
        
        // initialize dominators
        for (BasicBlock block : blocks) {
            block.clearDominatees();
            block.setDominatees(new HashSet<>(blocks));
        }

        // initialize entry block
        entry.clearDominatees();
        entry.addDominatee(entry);


        boolean dirty = true;
        while (dirty) {
            dirty = false;
            for (BasicBlock block : blocks) {
                if (block == entry) {
                    continue;
                }

                // Loop through all predecessors of the block
                // NOTE: Does not work if block is unreachable from entry
                HashSet<BasicBlock> predDomIntersection = new HashSet<>(blocks);
                for (BasicBlock pred : block.predecessors()) {
                    predDomIntersection.retainAll(pred.dominatees());
                }

                // Add self
                predDomIntersection.add(block);

                // Update dominators if necessary
                if (!block.dominatees().equals(predDomIntersection)) {
                    block.setDominatees(predDomIntersection);
                    dirty = true;
                }
            }
        }
    }

    public void computeDominanceFrontier () {
        // DF(X) = { Y | X dominates a predecessor of Y, but X does not strictly dominate Y }
        for (BasicBlock x : blocks) {
            HashSet<BasicBlock> df = new HashSet<>();
            for (BasicBlock y : blocks) {
                for (BasicBlock pred : y.predecessors()) {
                    if (pred.dominatees().contains(x)
                            && (x == y || !y.dominatees().contains(x))) {
                        df.add(y);
                    }
                }
            }
            x.setDominanceFrontier(df);
        }
    }

    public void computeVariableDefs () {
        for (BasicBlock block : blocks) {
            block.computeVariableDefs();
        }
    }

    public void convertToSSA () {
        // defs of each source variable
        HashMap<Symbol, HashSet<BasicBlock>> defs = new HashMap<>();
        for (BasicBlock block : blocks) {
            for (Variable variable : block.variableDefs()) {
                defs.computeIfAbsent(variable.symbol(), s -> new HashSet<>()).add(block);
            }
        }

        // iterated dominance frontier of those defs
        HashMap<Symbol, HashSet<BasicBlock>> phiInsertLocations = new HashMap<>();
        for (Symbol variable : defs.keySet()) {
            HashSet<BasicBlock> defBlocks = defs.get(variable);
            ArrayDeque<BasicBlock> work = new ArrayDeque<>(defBlocks);
            HashSet<BasicBlock> placed = new HashSet<>();

            while (!work.isEmpty()) {
                BasicBlock n = work.remove();
                for (BasicBlock y : n.dominanceFrontier()) {
                    if (placed.add(y)) {
                        phiInsertLocations.computeIfAbsent(variable, s -> new HashSet<>()).add(y);
                        if (!defBlocks.contains(y)) {
                            work.add(y);
                        }
                    }
                }
            }
        }

        // insert phis at the beginning of each block
        for (Symbol variable : defs.keySet()) {
            HashSet<BasicBlock> sites = phiInsertLocations.get(variable);
            if (sites == null) {
                continue;
            }
            for (BasicBlock block : sites) {
                List<Value> args = new ArrayList<>();
                for (int i = 0; i < block.predecessors().size(); i++) {
                    args.add(new Variable(variable));
                }
                Phi phi = new Phi(forest.nextInstrId(), new Variable(variable), args);
                block.instructions().add(0, phi);
            }
        }

        // dominator tree: idom is the strict dominator with the largest Dom set
        HashMap<BasicBlock, ArrayList<BasicBlock>> children = new HashMap<>();
        for (BasicBlock block : blocks) {
            children.put(block, new ArrayList<>());
        }
        for (BasicBlock block : blocks) {
            if (block == entry) {
                continue;
            }
            BasicBlock idom = null;
            for (BasicBlock d : block.dominatees()) {
                if (d == block) {
                    continue;
                }
                if (idom == null || d.dominatees().size() > idom.dominatees().size()) {
                    idom = d;
                }
            }
            if (idom != null) {
                children.get(idom).add(block);
            }
        }

        HashMap<Symbol, ArrayDeque<Integer>> stacks = new HashMap<>();
        for (Symbol variable : defs.keySet()) {
            ArrayDeque<Integer> st = new ArrayDeque<>();
            st.push(0);
            stacks.put(variable, st);
        }
        for (Symbol param : params) {
            ArrayDeque<Integer> st = stacks.computeIfAbsent(param, s -> new ArrayDeque<>());
            if (st.isEmpty()) {
                st.push(0);
            }
        }

        rename(entry, stacks, children);
    }

    public void convertFromSSA() {
        for (BasicBlock block : blocks) {
            for (TAC tac : block.instructions()) {
                // Skip elims
                if (tac.isEliminated()) continue;
                // Skip if not phi
                if (!(tac instanceof Phi phi)) continue;

                for (int j = 0; j < block.predecessors().size(); j++) {
                    BasicBlock pred = block.predecessors().get(j);
                    TAC last = pred.lastInstruction();
                    int at = last instanceof Jump ? pred.instructions().indexOf(last) : pred.instructions().size();
                    pred.instructions().add(at, new Move(forest.nextInstrId(), phi.dest(), phi.arg(j)));
                }
                
                phi.eliminate();
            }
        }
    }

    private static Variable version (Symbol sym, int def) {
        Variable v = new Variable(sym);
        v.setDef(def);
        return v;
    }

    private Value rewriteUse (Value value, HashMap<Symbol, ArrayDeque<Integer>> stacks) {
        if (!(value instanceof Variable v)) {
            return value;
        }
        ArrayDeque<Integer> st = stacks.get(v.symbol());
        if (st == null || st.isEmpty()) {
            return v;
        }
        return version(v.symbol(), st.peek());
    }

    private void setDest (TAC tac, Variable dest) {
        if (tac instanceof Assign a) {
            a.setDest(dest);
        } else if (tac instanceof Call c) {
            c.setDest(dest);
        }
    }

    private void rename (BasicBlock block, HashMap<Symbol, ArrayDeque<Integer>> stacks,
            HashMap<BasicBlock, ArrayList<BasicBlock>> children) {

        for (TAC tac : block.instructions()) {
            if (!(tac instanceof Phi)) {
                tac.replaceUses(v -> rewriteUse(v, stacks));
            }
            if (tac.dest() != null) {
                Symbol sym = tac.dest().symbol();
                ArrayDeque<Integer> st = stacks.computeIfAbsent(sym, s -> {
                    ArrayDeque<Integer> init = new ArrayDeque<>();
                    init.push(0);
                    return init;
                });
                setDest(tac, version(sym, tac.id()));
                st.push(tac.id());
            }
        }

        for (BasicBlock succ : block.successors()) {
            int j = succ.predecessors().indexOf(block);
            for (TAC tac : succ.instructions()) {
                if (!(tac instanceof Phi phi)) {
                    break;
                }
                ArrayDeque<Integer> st = stacks.get(phi.dest().symbol());
                if (st != null && !st.isEmpty()) {
                    phi.setArg(j, version(phi.dest().symbol(), st.peek()));
                }
            }
        }

        for (BasicBlock child : children.get(block)) {
            rename(child, stacks, children);
        }

        for (TAC tac : block.instructions()) {
            if (tac.dest() != null) {
                stacks.get(tac.dest().symbol()).pop();
            }
        }
    }

    public Set<Variable> uninitializedVariables() {
        LivenessAnalysis liveness = new LivenessAnalysis();
        liveness.analyze(this);

        Set<Variable> result = new HashSet<>();
        for (Variable v : liveness.inOf(entry, null)) {
            if (params.contains(v.symbol())) continue;
            result.add(v);
        }
        return result;
    }

    public void checkUninitializedVariables() {
        Set<Variable> vars = uninitializedVariables();

        for (Variable var : vars) {
            // temporaries are always written before they are read
            if (var.symbol().name().startsWith("_t")) continue;

            // arrays are zero filled already
            if (var.type() instanceof types.ArrayType) continue;

            // Warning message
            System.out.println("Warning: " + var.symbol().name() + " is used before it is initialized.");

            // Add zero initalization
            Value zero;
            if (var.type() instanceof types.BoolType) {
                zero = new ir.tac.Literal(new ast.BoolLiteral(0, 0, new robusta.Token("false", 0, 0)));
            } else if (var.type() instanceof types.FloatType) {
                zero = new ir.tac.Literal(new ast.FloatLiteral(0, 0, robusta.Token.FLOAT_VAL(0.0f, 0, 0)));
            } else {
                zero = new ir.tac.Literal(new ast.IntegerLiteral(0, 0, robusta.Token.INT_VAL(0, 0, 0)));
            }
            entry.instructions().add(0, new Move(forest.nextInstrId(), var, zero));
        }
    }
    
    // assumes there are no phis
    // returns the reload versions
    // every variable in group shares the slot at addr
    public Set<Variable> spill(Set<Variable> group, Value addr) {
        Set<Variable> created = new HashSet<>();
        for (BasicBlock block : blocks) {
            ListIterator<TAC> it = block.instructions().listIterator();
            while (it.hasNext()) {
                TAC tac = it.next();
                if (tac.isEliminated()) {
                    continue;
                }

                // eliminate moves
                if (tac instanceof Move m && group.contains(m.dest()) && group.contains(m.operand())) {
                    m.eliminate();
                    continue;
                }

                // if they share the same value, we only need one reload
                Variable used = null;
                for (Value x : tac.uses()) {
                    if (x instanceof Variable var && group.contains(var)) {
                        used = var;
                        break;
                    }
                }

                // reload into a fresh SSA version
                if (used != null) {
                    int id = forest.nextInstrId();
                    Variable reload = version(used.symbol(), id);
                    tac.replaceUses(x -> group.contains(x) ? reload : x);

                    it.previous();
                    it.add(new Load(id, reload, addr));
                    it.next();
                    created.add(reload);
                }

                // store right after the def
                if (tac.dest() != null && group.contains(tac.dest())) {
                    it.add(new Store(forest.nextInstrId(), tac.dest(), addr));
                }
            }
        }
        return created;
    }
}
