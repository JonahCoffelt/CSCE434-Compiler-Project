package ir.cfg;
import ir.tac.Call;
import ir.tac.TAC;
import ir.tac.Variable;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;


public class ReachingDefinitionAnalysis implements IRAnalyzer {

    private final Set<BasicBlock> visited = new HashSet<>();
    private Set<TAC> current;

    @Override
    public void analyze(CFG cfg) {
        visited.clear();
        BFS(cfg);
    }

    @Override
    public void BFS(CFG cfg) {
         Queue<BasicBlock> queue = new ArrayDeque<>();
        queue.add(cfg.entry());

        while (!queue.isEmpty()) {
            BasicBlock block = queue.poll();
            if (!merge(block)) continue;

            // empty block
            if (block.instructions().isEmpty()) {
                queue.addAll(block.successors());
                continue;
            }

            current = new HashSet<>(block.instructions().get(0).reachingDef());
            for (TAC tac : block.instructions()) {
                tac.setReachingDef(current);
                kill(tac);
                gen(tac);
            }

            queue.addAll(block.successors());
        }
    }

    @Override
    public void gen(TAC tac) {
        // calls stay in the set so passes can see a global may have changed
        if (tac.isEliminated()) return;
        if (tac.dest() == null && !(tac instanceof Call)) return;
        current.add(tac);
    }

    @Override
    public void kill(TAC tac) {
        if (tac.isEliminated()) return;
        Variable d = tac.dest();
        if (d == null) return;
        current.removeIf(def -> d.equals(def.dest()));
    }

    @Override
    public boolean merge(BasicBlock block) {
        Set<TAC> newIn = new HashSet<>();
        for (BasicBlock pred : block.predecessors()) {
            if (visited.contains(pred)) {
                newIn.addAll(outOf(pred));
            }
        }

        // empty block
        if (block.instructions().isEmpty()) {
            visited.add(block);
            return true;
        }

        TAC first = block.instructions().get(0);
        if (visited.contains(block) && first.reachingDef().equals(newIn)) {
            return false; 
        }

        first.setReachingDef(newIn);
        visited.add(block);
        return true;
    }

    // Helper method to get the reaching definitions of the last instruction in a block
    private Set<TAC> outOf(BasicBlock block) {
        List<TAC> instrs = block.instructions();

        // if empty, union pred outs
        if (instrs.isEmpty()) {
            Set<TAC> result = new HashSet<>();
            for (BasicBlock pred : block.predecessors()) {
                if (visited.contains(pred)) {
                    result.addAll(outOf(pred));
                }
            }
            return result;
        }

        TAC last = instrs.get(instrs.size() - 1);
        current = new HashSet<>(last.reachingDef());
        kill(last);
        gen(last);
        return current;
    }
}