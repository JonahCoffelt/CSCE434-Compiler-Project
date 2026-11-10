package ir.cfg;
import ir.tac.BinaryOp;
import ir.tac.ExpressionKey;
import ir.tac.TAC;
import ir.tac.Variable;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;


public class AvailableExpressionAnalysis implements IRAnalyzer {

    private final Set<BasicBlock> visited = new HashSet<>();
    private Set<ExpressionKey> current;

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

            current = new HashSet<>(block.instructions().get(0).availableIn());
            for (TAC tac : block.instructions()) {
                tac.setAvailableIn(current);
                kill(tac);
                gen(tac);
            }

            queue.addAll(block.successors());
        }
    }

    @Override
    public void gen(TAC tac) {
        if (tac.isEliminated() || !(tac instanceof BinaryOp b)) return;
        current.add(new ExpressionKey(b));
    }

    @Override
    public void kill(TAC tac) {
        // drop every expression that uses the variable being redefined
        Variable d = tac.dest();
        if (tac.isEliminated() || d == null) return;
        current.removeIf(k -> d.equals(k.left()) || d.equals(k.right()));
    }

    @Override
    public boolean merge(BasicBlock block) {
        // an expression is available only if it is available out of every predecessor
        Set<ExpressionKey> newIn = meetOfPreds(block);

        // empty block
        if (block.instructions().isEmpty()) {
            visited.add(block);
            return true;
        }

        TAC first = block.instructions().get(0);
        if (visited.contains(block) && first.availableIn().equals(newIn)) {
            return false;
        }

        first.setAvailableIn(newIn);
        visited.add(block);
        return true;
    }

    // Helper method to intersect the outs of the visited predecessors
    private Set<ExpressionKey> meetOfPreds(BasicBlock block) {
        Set<ExpressionKey> result = null;
        for (BasicBlock pred : block.predecessors()) {
            if (!visited.contains(pred)) continue;
            Set<ExpressionKey> out = outOf(pred);
            if (result == null) result = new HashSet<>(out);
            else result.retainAll(out);
        }
        return result == null ? new HashSet<>() : result;
    }

    // Helper method to get the available expressions after the last instruction in a block
    private Set<ExpressionKey> outOf(BasicBlock block) {
        List<TAC> instrs = block.instructions();

        // if empty, intersect pred outs
        if (instrs.isEmpty()) {
            return meetOfPreds(block);
        }

        TAC last = instrs.get(instrs.size() - 1);
        current = new HashSet<>(last.availableIn());
        kill(last);
        gen(last);
        return current;
    }
}
