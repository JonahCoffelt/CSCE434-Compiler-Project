package ir.cfg;
import java.util.ArrayDeque;
import java.util.Queue;


public class ReachingDefinitionAnalysis implements IRAnalyzer {

    @Override
    public void analyze(CFG cfg) {
        BFS(cfg);
    }

    private void BFS(CFG cfg) {
        Queue<BasicBlock> queue = new ArrayDeque<>();
        queue.add(cfg.entry());

        while (!queue.isEmpty()) {
            BasicBlock current = queue.poll();

            // Merge the current block with the previous block
            merge(current);

            // Kill and gen the instructions in the current block
            for (TAC tac : current.instructions()) {
                kill(tac);
                gen(tac);
            }

            // Add the successors to the queue
            for (BasicBlock successor : current.successors()) {
                queue.add(successor);
            }
        }
    }

    private void gen(TAC tac) {

    }

    private void kill(TAC tac) {

    }

    private boolean merge(BasicBlock block) {
        // Merge the current block with the previous blocks

    }
}