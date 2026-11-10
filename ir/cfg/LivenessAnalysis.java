package ir.cfg;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import ir.tac.TAC;
import ir.tac.Variable;


public class LivenessAnalysis implements IRAnalyzer {

    private Set<Variable> current;

    @Override
    public void analyze(CFG cfg) {
        BFS(cfg);
    }

    @Override
    public void BFS(CFG cfg) {
        Queue<BasicBlock> queue = new ArrayDeque<>();
        queue.add(cfg.exit());

        while (!queue.isEmpty()) {
            BasicBlock block = queue.poll();
            if (!merge(block)) continue;

            int n_instructions = block.instructions().length;
            current = new HashSet<>(block.instructions().get(n_instructions - 1).liveOut());

            for (int i = n_instructions; i >= 0; i--) {
                TAC tac = block.instructions().get(i);
                tac.setLiveOut(current);
                kill(tac);
                gen(tac);
            }

            queue.addAll(block.predecessors());
        }
    }

    @Override
    public void gen(TAC tac) {
        // TODO
    }

    @Override
    public void kill(TAC tac) {
        // TODO
    }

    @Override
    public boolean merge(BasicBlock block) {
        // Returns true if liveness set changed from merge 
        // TODO
    }
}