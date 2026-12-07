package ra;

import ir.cfg.BasicBlock;
import ir.cfg.CFG;
import ir.cfg.LivenessAnalysis;
import ir.tac.Move;
import ir.tac.TAC;
import ir.tac.Variable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class RIG {
    private final Map<Variable, Vertex> adj = new HashMap<>();

    public RIG(CFG cfg) {
        new LivenessAnalysis().analyze(cfg);

        for (BasicBlock block : cfg.blocks()) {
            for (TAC tac : block.instructions()) {
                if (tac.isEliminated()) {
                    continue;
                }

                // add nodes from live sets
                for (Variable v : tac.liveIn()) addNode(v);
                for (Variable v : tac.liveOut()) addNode(v);

                // get destination
                Variable d = tac.dest();
                if (d == null) continue;

                // destination is not guaranteed to be live
                addNode(d);

                // record move instruction
                Variable src = null;
                if (tac instanceof Move m && m.operand() instanceof Variable s) {
                    src = s;
                    addMove(d, s);
                }

                // dest interferes with anything live unless it's a move
                for (Variable v : tac.liveOut()) {
                    if (!v.equals(src)) addInterference(d, v);
                }
            }
        }

        // add variables that are live at the beginning of the tac
        for (TAC tac : cfg.entry().instructions()) {
            if (tac.isEliminated()) continue;
            for (Variable a : tac.liveIn()) {
                for (Variable b : tac.liveIn()) addInterference(a, b);
            }

            // only run for first live tac
            break;
        }
    }

    // empty graph used by copy
    private RIG() {}

    public final void addNode(Variable v) {
        if (adj.containsKey(v)) {
            return;
        }

        adj.put(v, new Vertex(v));
    }

    public final void addInterference(Variable a, Variable b) {
        if (a.equals(b)) {
            return;
        }

        // in case one was not inserted already
        addNode(a);
        addNode(b);

        adj.get(a).interference.add(adj.get(b));
        adj.get(b).interference.add(adj.get(a));
    }

    public final void addMove(Variable a, Variable b) {
        if (a.equals(b)) {
            return;
        }

        // in case one was not inserted already
        addNode(a);
        addNode(b);

        adj.get(a).move.add(adj.get(b));
        adj.get(b).move.add(adj.get(a));
    }

    public Vertex vertex(Variable v) {
        return adj.get(v);
    }

    // distinct vertices sorted so callers iterate the same way every run
    public List<Vertex> vertices() {
        return adj.values().stream().distinct().sorted(Vertex.BY_HEAD).toList();
    }

    public Set<Vertex> lessThanK(int k) {
        return adj.values().stream()
            .filter(v -> v.degree() < k)
            .collect(Collectors.toSet());
    }

    public boolean isSimplified() {
        return adj.isEmpty();
    }

    // detach v from the graph
    public void remove(Vertex v) {
        for (Vertex n : v.interference) {
            n.interference.remove(v);
        }
        for (Vertex n : v.move) {
            n.move.remove(v);
        }
        for (Variable var : v.variables) {
            adj.remove(var);
        }
    }

    public void coalesce(Vertex a, Vertex b) {
        if (a == b) {
            return;
        }

        a.variables.addAll(b.variables);

        // point b's interference neighbors at a
        for (Vertex n : b.interference) {
            n.interference.remove(b);
            n.interference.add(a);
            a.interference.add(n);
        }

        // point b's move neighbors at a without a self move
        for (Vertex n : b.move) {
            n.move.remove(b);
            if (n != a) {
                n.move.add(a);
                a.move.add(n);
            }
        }
        a.move.remove(b);

        // remap b's variables to the merged vertex
        for (Variable v : b.variables) {
            adj.put(v, a);
        }
    }

    // deep copy
    public RIG copy() {
        RIG clone = new RIG();

        // one new vertex per old vertex even when shared by many variables
        Map<Vertex, Vertex> fresh = new HashMap<>();
        for (Vertex old : adj.values()) {
            if (!fresh.containsKey(old)) {
                Vertex copy = new Vertex();
                copy.variables.addAll(old.variables);
                fresh.put(old, copy);
            }
        }

        // rebuild edges so they point at the new vertices
        for (Map.Entry<Vertex, Vertex> entry : fresh.entrySet()) {
            Vertex old = entry.getKey();
            Vertex copy = entry.getValue();
            for (Vertex n : old.interference) {
                copy.interference.add(fresh.get(n));
            }
            for (Vertex n : old.move) {
                copy.move.add(fresh.get(n));
            }
        }

        for (Map.Entry<Variable, Vertex> entry : adj.entrySet()) {
            clone.adj.put(entry.getKey(), fresh.get(entry.getValue()));
        }
        return clone;
    }
}
