package ir.cfg;

import ir.tac.Adda;
import ir.tac.Arrcpy;
import ir.tac.Assign;
import ir.tac.BinaryOp;
import ir.tac.Bra;
import ir.tac.Branch;
import ir.tac.Call;
import ir.tac.GlobalAddress;
import ir.tac.Jump;
import ir.tac.Lea;
import ir.tac.Literal;
import ir.tac.Load;
import ir.tac.LocalAddress;
import ir.tac.Move;
import ir.tac.Not;
import ir.tac.Output;
import ir.tac.Phi;
import ir.tac.Push;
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
import robusta.Token;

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
            removeEdge(block, succ);
        }
        for (BasicBlock pred : new ArrayList<>(block.predecessors())) {
            pred.removeSuccessor(block);
        }
        blocks.remove(block);
        if (exit == block) {
            exit = null;
        }
    }

    // removes the edge pred -> succ and drops pred's argument from succ's phis
    // (phi arg j belongs to predecessor j, so this must happen before the edge goes)
    // a phi left with one argument is just a copy, so it becomes a move
    public void removeEdge (BasicBlock pred, BasicBlock succ) {
        int j = succ.predecessors().indexOf(pred);
        if (j < 0) {
            return;
        }
        List<TAC> instrs = succ.instructions();
        for (int i = 0; i < instrs.size(); i++) {
            if (!(instrs.get(i) instanceof Phi phi)) continue;
            phi.args().remove(j);
            if (!phi.isEliminated() && phi.args().size() == 1) {
                instrs.set(i, new Move(phi.id(), phi.dest(), phi.arg(0)));
                OptimizationLog.changed(this, phi.toString(), instrs.get(i));
            }
        }
        pred.removeSuccessor(succ);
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

    // drop blocks not reachable from entry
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
                OptimizationLog.note(this, "removed unreachable block BB" + block.num());
                removeBlock(block);
            }
        }
    }

    public void joinBlocks() {
        // repeat so chains (A -> B -> C) fully collapse
        boolean joined = false;
        boolean merged = true;
        while (merged) {
            merged = false;

            // loop over a copy: merged successors are removed from blocks
            for (BasicBlock block : new ArrayList<>(blocks)) {
                // Skip blocks already merged away
                if (!blocks.contains(block)) continue;

                // Only compress if we have one successor and their only entrance is through us
                if (block.successors().size() != 1) continue;

                // Only compress if their only entrance is through us
                BasicBlock successor = block.successors().get(0);
                if (block.successors().get(0).predecessors().size() != 1) continue;

                // Never merge a block into itself (self loop) or swallow the entry
                if (successor == block || successor == entry) continue;

                OptimizationLog.note(this, "merged BB" + successor.num() + " into BB" + block.num());

                // A jump to the successor is no longer needed
                if (block.lastInstruction() instanceof Bra bra) {
                    bra.eliminate();
                    OptimizationLog.eliminated(this, bra);
                }

                // copy only live phis over
                List<TAC> succInstrs = successor.instructions();
                succInstrs.removeIf(tac -> tac instanceof Phi && tac.isEliminated());
                for (int i = 0; i < succInstrs.size(); i++) {
                    if (succInstrs.get(i) instanceof Phi phi) {
                        succInstrs.set(i, new Move(phi.id(), phi.dest(), phi.arg(0)));
                        OptimizationLog.changed(this, phi.toString(), succInstrs.get(i));
                    }
                }

                // Take all their instructions
                block.instructions().addAll(successor.instructions());

                // Take all their successors (in place, so phi arg positions stay correct)
                block.removeSuccessor(successor);
                for (BasicBlock next : new ArrayList<>(successor.successors())) {
                    next.replacePredecessor(successor, block);
                }

                // Remove from cfg
                blocks.remove(successor);
                if (exit == successor) {
                    exit = block;
                }
                merged = true;
                joined = true;
            }
        }

        // block structure changed: refresh dominators (CSE uses them)
        if (joined) {
            computeDominators();
            computeDominanceFrontier();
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

    // replaces phis with moves at the end of each predecessor
    // - critical edges are split first so a move only runs on its own edge (lost copy problem)
    // - all moves on one edge act as one parallel copy (swap problem)
    public void convertFromSSA() {
        // dead phis would become moves that hold registers across loops
        removeDeadPhis();

        // copy: blocks are added while splitting
        for (BasicBlock block : new ArrayList<>(blocks)) {
            List<Phi> phis = new ArrayList<>();
            for (TAC tac : block.instructions()) {
                if (tac instanceof Phi phi && !phi.isEliminated()) {
                    phis.add(phi);
                }
            }
            if (phis.isEmpty()) continue;

            for (int j = 0; j < block.predecessors().size(); j++) {
                BasicBlock pred = block.predecessors().get(j);

                // critical edge: pred has another successor, so give this edge its own block
                if (pred.successors().size() > 1) {
                    pred = splitEdge(pred, block);
                }

                // gather this edge's parallel copy: phi.dest <- phi.arg(j)
                List<Variable> dests = new ArrayList<>();
                List<Value> srcs = new ArrayList<>();
                for (Phi phi : phis) {
                    if (!phi.dest().equals(phi.arg(j))) {
                        dests.add(phi.dest());
                        srcs.add(phi.arg(j));
                    }
                }

                // insert before the block's jump, if any
                TAC last = pred.lastInstruction();
                int at = last instanceof Jump ? pred.instructions().indexOf(last) : pred.instructions().size();
                pred.instructions().addAll(at, sequentialize(dests, srcs));
            }

            for (Phi phi : phis) {
                phi.eliminate();
            }
        }

        applyLiteralLowering();
    }

    // eliminates phis no real instruction reads, even dead cycles that liveness based dce keeps
    private void removeDeadPhis () {
        HashMap<Variable, Phi> phiDefs = new HashMap<>();
        ArrayDeque<Value> work = new ArrayDeque<>();
        for (BasicBlock block : blocks) {
            for (TAC tac : block.instructions()) {
                if (tac.isEliminated()) continue;
                if (tac instanceof Phi phi) {
                    phiDefs.put(phi.dest(), phi);
                } else {
                    work.addAll(tac.uses());
                }
            }
        }

        // a phi is needed when something needed reads it
        HashSet<Phi> needed = new HashSet<>();
        while (!work.isEmpty()) {
            if (!(work.pop() instanceof Variable var)) continue;
            Phi phi = phiDefs.get(var);
            if (phi != null && needed.add(phi)) {
                work.addAll(phi.args());
            }
        }

        for (Phi phi : phiDefs.values()) {
            if (!needed.contains(phi)) phi.eliminate();
        }
    }

    // new block on the edge pred -> succ; returns it
    private BasicBlock splitEdge (BasicBlock pred, BasicBlock succ) {
        BasicBlock mid = newBlock();
        pred.splitEdge(succ, mid);

        // a jump to succ now goes to mid
        if (pred.lastInstruction() instanceof Jump jump && jump.target() == succ) {
            jump.setTarget(mid);
        }

        // explicit jump: mid is placed at the end of the block list, not next to succ
        mid.addTAC(new Bra(forest.nextInstrId(), succ));
        return mid;
    }

    // orders a parallel copy (all dests[i] <- srcs[i] at once) into sequential moves
    private List<TAC> sequentialize (List<Variable> dests, List<Value> srcs) {
        List<TAC> moves = new ArrayList<>();
        dests = new ArrayList<>(dests);
        srcs = new ArrayList<>(srcs);

        while (!dests.isEmpty()) {
            // a copy is safe if no other pending copy still needs to read its dest
            int ready = -1;
            for (int i = 0; i < dests.size() && ready < 0; i++) {
                if (!srcs.contains(dests.get(i))) {
                    ready = i;
                }
            }

            if (ready >= 0) {
                moves.add(new Move(forest.nextInstrId(), dests.remove(ready), srcs.remove(ready)));
                continue;
            }

            // only cycles are left (e.g. a <- b, b <- a): save one dest in a temp to break it
            Variable saved = dests.get(0);
            Variable temp = forest.newTemp(saved.type());
            moves.add(new Move(forest.nextInstrId(), temp, saved));
            for (int i = 0; i < srcs.size(); i++) {
                if (srcs.get(i).equals(saved)) {
                    srcs.set(i, temp);
                }
            }
        }
        return moves;
    }

    // puts literals into temps where DLX needs a register:
    // - binary ops with a literal on the left (non-commutative, or both sides literal)
    // - write / store / branch values, not operands, and call arguments
    public void applyLiteralLowering () {
        for (BasicBlock block : blocks) {
            ListIterator<TAC> it = block.instructions().listIterator();
            while (it.hasNext()) {
                TAC tac = it.next();
                if (tac.isEliminated()) continue;

                // loads go before tac
                it.previous();

                if (tac instanceof BinaryOp op) {
                    if (op.left() instanceof Literal lit
                            && (!op.isCommutative() || op.right() instanceof Literal)) {
                        op.setLeft(lowerLiteral(lit, it));
                    }

                    // array base needs a register
                    if (op instanceof Adda && isAddress(op.left())) {
                        op.setLeft(lowerAddress(op.left(), it));
                    }
                } else if (tac instanceof Output out) {
                    if (out.value() instanceof Literal lit) out.setValue(lowerLiteral(lit, it));
                } else if (tac instanceof Store store) {
                    if (store.value() instanceof Literal lit) store.setValue(lowerLiteral(lit, it));
                } else if (tac instanceof Branch branch) {
                    if (branch.value() instanceof Literal lit) branch.setValue(lowerLiteral(lit, it));
                } else if (tac instanceof Not not) {
                    if (not.operand() instanceof Literal lit) not.setOperand(lowerLiteral(lit, it));
                } else if (tac instanceof Call call) {
                    for (Value arg : call.args()) {
                        Value pushed = arg;
                        if (arg instanceof Literal lit) {
                            pushed = lowerLiteral(lit, it);
                        } else if (isAddress(arg)) {
                            pushed = lowerAddress(arg, it);
                        }
                        it.add(new Push(forest.nextInstrId(), pushed));
                    }
                    call.clearArgs();
                } else if (tac instanceof Arrcpy arr) {
                    // store size into R27 so we can still color with k=2 registers
                    if (arr.count() instanceof Variable count) {
                        Symbol slotSym = new Symbol(Token.IDENT("_arrcpy_count_" + arr.id(), 0, 0), new types.IntType());
                        LocalAddress slot = new LocalAddress(slotSym);
                        it.add(new Store(forest.nextInstrId(), count, slot));
                        arr.setCount(slot);
                    }
                }

                // back past tac
                it.next();
            }
        }
    }

    // inserts "temp = move lit" at the iterator position, returns temp
    private Variable lowerLiteral (Literal lit, ListIterator<TAC> it) {
        Variable temp = forest.newTemp(lit.type());
        it.add(new Move(forest.nextInstrId(), temp, lit));
        return temp;
    }

    private static boolean isAddress (Value v) {
        return v instanceof LocalAddress || v instanceof GlobalAddress;
    }

    private Variable lowerAddress (Value addr, ListIterator<TAC> it) {
        Variable temp = forest.newTemp(addr.type());
        it.add(new Lea(forest.nextInstrId(), temp, addr));
        return temp;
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

    public Set<Variable> uninitializedVariables(boolean ignoreGlobalStores) {
        LivenessAnalysis liveness = new LivenessAnalysis(true, ignoreGlobalStores);
        liveness.analyze(this);

        Set<Variable> result = new HashSet<>();
        for (Variable v : liveness.inOf(entry, null)) {
            if (params.contains(v.symbol())) continue;

            // remove temps
            if (v.symbol().name().startsWith("_t")) continue;

            // arrays are filled with 0s
            if (v.type() instanceof types.ArrayType) continue;
            result.add(v);
        }
        return result;
    }

    // drop unused loads or writes without changes
    public void pruneUnusedGlobals() {
        Set<Symbol> touched = new HashSet<>();
        Set<Symbol> written = new HashSet<>();

        for (BasicBlock block : blocks) {
            for (TAC tac : block.instructions()) {
                if (LivenessAnalysis.isGlobalLoad(tac) || LivenessAnalysis.isGlobalWriteBack(tac)) {
                    continue;
                }

                if (tac.dest() != null) {
                    touched.add(tac.dest().symbol());
                    written.add(tac.dest().symbol());
                }

                for (Value v : tac.uses()) {
                    if (v instanceof Variable x) {
                        touched.add(x.symbol());
                    }
                }
            }
        }

        // untouched globals stay in mem
        for (BasicBlock block : blocks) {
            block.instructions().removeIf(tac ->
                (LivenessAnalysis.isGlobalLoad(tac) && !touched.contains(tac.dest().symbol()))
                || (LivenessAnalysis.isGlobalWriteBack(tac) && !written.contains(((Variable) ((Store) tac).value()).symbol()))
            );
        }
    }

    public void checkUninitializedVariables() {
        // warn about uninit and move 0
        for (Variable var : uninitializedVariables(true)) {
            System.out.println("Warning: " + var.symbol().name() + " is used before it is initialized.");
            zeroAtEntry(var);
        }

        // drop write back for uninit globals
        Set<Variable> defined = new HashSet<>();
        for (BasicBlock block : blocks) {
            for (TAC tac : block.instructions()) {
                if (tac.dest() != null) defined.add(tac.dest());
            }
        }
        for (BasicBlock block : blocks) {
            block.instructions().removeIf(tac -> LivenessAnalysis.isGlobalWriteBack(tac)
                && !defined.contains((Variable) ((Store) tac).value()));
        }

        for (Variable var : uninitializedVariables(false)) {
            zeroAtEntry(var);
        }
    }

    private void zeroAtEntry(Variable var) {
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
