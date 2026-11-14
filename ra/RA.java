package ra;

import ir.cfg.CFG;
import ir.tac.LocalAddress;
import ir.tac.Variable;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.Stack;
import robusta.Symbol;
import robusta.Token;

public class RA {
    private Allocations allocs = new Allocations();
    private RIG rig;
    private int nextSlot = 0;

    public void allocate(CFG cfg, int k) {
        Set<Variable> unspillable = new HashSet<>();
        reset();

        while (true) {
            rig = new RIG(cfg);

            // coalesce
            boolean coalesced = true;
            while (coalesced) {
                coalesced = false;
                for (Vertex a : rig.vertices()) {
                    for (Vertex b : a.move) {
                        if (!a.canCoalesce(b, k)) continue;
                        rig.coalesce(a, b);
                        coalesced = true;
                        break;
                    }
                    if (coalesced) break;
                }
            }

            // simplify
            Stack<Variable> stack = new Stack<>();
            RIG graph = rig.copy();
            while (!graph.isSimplified()) {
                Set<Vertex> lk = graph.lessThanK(k);
                Vertex best;

                // troublesome
                if (lk.isEmpty()) {
                    Set<Vertex> candidates = new HashSet<>();
                    for (Vertex v : graph.vertices()) {
                        if (Collections.disjoint(v.variables, unspillable)) {
                            candidates.add(v);
                        }
                    }
                    best = Collections.max(candidates.isEmpty() ? graph.vertices() : candidates);
                } else {
                    best = Collections.max(lk);
                }

                // transfer to stack
                stack.add(best.getVariableHead());
                graph.remove(best);
            }

            // attempt color without spilling
            Set<Vertex> troublesome = new HashSet<>();
            boolean colored = true;
            while (!stack.isEmpty()) {
                Variable var = stack.pop();
                Vertex top = rig.vertex(var);
                int color = top.color(k);

                if (color < 0) {
                    colored = false;
                    troublesome.add(top);
                } 
            }

            // success
            if (colored) {
                for (Vertex vertex : rig.vertices()) {
                    for (Variable v : vertex.variables) {
                        allocs.registers.put(v, vertex.color);
                    }
                }
                break;
            }

            // failed - spill troublesome variables in CFG
            boolean spilled = false;
            for (Vertex t : troublesome) {
                Set<Variable> group = new HashSet<>(t.variables);
                group.removeAll(unspillable);
                if (group.isEmpty()) continue;

                // coalesced variables never interfere so they can share one slot
                Variable head = Collections.max(group);
                Symbol slot = new Symbol(Token.IDENT("_spill_" + head, 0, 0), head.type());
                int index = nextSlot++;
                for (Variable v : group) {
                    allocs.spills.put(v, index);
                }

                // don't spill reloads again
                unspillable.addAll(cfg.spill(group, new LocalAddress(slot)));
                unspillable.addAll(group);
                spilled = true;
            }

            // nothing left to spill so retrying would loop forever
            if (!spilled) {
                throw new IllegalStateException("register allocation failed with k = " + k);
            }
        }
    }

    public Allocations allocs() {
        return allocs;
    }

    public void reset() {
        allocs = new Allocations();
        nextSlot = 0;
    }
}
