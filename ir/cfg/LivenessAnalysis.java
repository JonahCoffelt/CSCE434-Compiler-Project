package ir.cfg;
import ir.tac.GlobalAddress;
import ir.tac.Load;
import ir.tac.Phi;
import ir.tac.Store;
import ir.tac.TAC;
import ir.tac.Value;
import ir.tac.Variable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;


public class LivenessAnalysis implements IRAnalyzer {

    private final Set<BasicBlock> visited = new HashSet<>();
    private Set<Variable> current;

    // when set, a phi whose result is dead does not make its args live
    private final boolean ignoreDeadPhis;

    // when set, storing a global to its own address does not count as a use
    private final boolean ignoreGlobalStores;

    public LivenessAnalysis() {
        this(false, false);
    }

    public LivenessAnalysis(boolean ignoreDeadPhis, boolean ignoreGlobalStores) {
        this.ignoreDeadPhis = ignoreDeadPhis;
        this.ignoreGlobalStores = ignoreGlobalStores;
    }

    // store writes global back to its memory address
    public static boolean isGlobalWriteBack(TAC tac) {
        return tac instanceof Store st
            && st.address() instanceof GlobalAddress g
            && st.value() instanceof Variable v
            && v.symbol() == g.symbol();
    }

    // load reads global from its memory address into its own variable
    public static boolean isGlobalLoad(TAC tac) {
        return tac instanceof Load ld
            && ld.operand() instanceof GlobalAddress g
            && ld.dest().symbol() == g.symbol();
    }

    @Override
    public void analyze(CFG cfg) {
        visited.clear();
        BFS(cfg);
    }

    @Override
    public void BFS(CFG cfg) {
        // seed every block so ones that can't reach the exit still get visited
        List<BasicBlock> reversed = new ArrayList<>(cfg.blocks());
        Collections.reverse(reversed);
        Queue<BasicBlock> queue = new ArrayDeque<>(reversed);

        while (!queue.isEmpty()) {
            BasicBlock block = queue.poll();
            boolean first = visited.add(block);
            if (!merge(block) && !first) continue;

            // handle empty case
            if (block.instructions().isEmpty()) { queue.addAll(block.predecessors()); continue; }

            int n_instructions = block.instructions().size();
            current = new HashSet<>(block.instructions().get(n_instructions - 1).liveOut());

            for (int i = n_instructions - 1; i >= 0; i--) {
                TAC tac = block.instructions().get(i);
                tac.setLiveOut(current);
                kill(tac);
                gen(tac);
                tac.setLiveIn(current);
            }

            queue.addAll(block.predecessors());
        }
    }

    @Override
    public void gen(TAC tac) {
        if (tac.isEliminated() || tac instanceof Phi) return;
        if (ignoreGlobalStores && isGlobalWriteBack(tac)) return;
        for (Value v : tac.uses()) {
            if (v instanceof Variable x) current.add(x);
        }
    }

    @Override
    public void kill(TAC tac) {
        if (tac.isEliminated() || tac.dest() == null) return;
        current.remove(tac.dest());
    }

    @Override
    public boolean merge(BasicBlock block) {
        Set<Variable> newOut = new HashSet<>();
        for (BasicBlock succ : block.successors()) {
            if (visited.contains(succ)) {
                newOut.addAll(inOf(succ, block));
            }
        }

        // empty block
        if (block.instructions().isEmpty()) {
            visited.add(block);
            return true;
        }

        // the block's out set lives on its last instruction
        TAC last = block.instructions().get(block.instructions().size() - 1);
        if (visited.contains(block) && last.liveOut().equals(newOut)) {
            return false;
        }

        last.setLiveOut(newOut);
        visited.add(block);
        return true;
    }

    // Helper method to get the live-in set of a block, as seen along the edge from -> block
    Set<Variable> inOf(BasicBlock block, BasicBlock from) {
        List<TAC> instrs = block.instructions();
        Set<Variable> result = new HashSet<>();

        // if empty, union succ ins
        if (instrs.isEmpty()) {
            for (BasicBlock succ : block.successors()) {
                if (visited.contains(succ)) {
                    result.addAll(inOf(succ, block));
                }
            }
            return result;
        }

        // live-in of the block is the live-in of its first instruction
        TAC first = instrs.get(0);
        current = new HashSet<>(first.liveOut());
        kill(first);
        gen(first);
        result.addAll(current);

        // a phi arg is only live on the edge from its own predecessor
        int j = block.predecessors().indexOf(from);
        for (TAC tac : instrs) {
            if (!(tac instanceof Phi phi)) break;
            if (phi.isEliminated()) continue;
            if (ignoreDeadPhis && !phi.liveOut().contains(phi.dest())) continue;
            if (phi.arg(j) instanceof Variable v) result.add(v);
        }
        return result;
    }
}