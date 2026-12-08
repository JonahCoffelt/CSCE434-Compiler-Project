package ra;

import code_gen.DLXEmitter;
import ir.cfg.BasicBlock;
import ir.cfg.CFG;
import ir.tac.Load;
import ir.tac.LocalAddress;
import ir.tac.Move;
import ir.tac.Return;
import ir.tac.Store;
import ir.tac.TAC;
import ir.tac.Variable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Stack;
import robusta.Symbol;
import robusta.Token;

public class RA {
    private Allocations allocs = new Allocations();
    private RIG rig;
    private int nextSlot = 0;

    // colors are register number minus one, see DLXEmitter.reg
    private static final int RETURN_VALUE_COLOR = DLXEmitter.RETURN_VALUE_REG - 1;
    private static final int RETURN_ADDRESS_COLOR = DLXEmitter.RETURN_ADDRESS_REG - 1;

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
                    for (Vertex b : a.move.stream().sorted(Vertex.BY_HEAD).toList()) {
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
            // list keeps stack pop order so spill slots are assigned the same way every run
            List<Vertex> troublesome = new ArrayList<>();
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
                // a slot holds one word even for array pointers
                Symbol slot = new Symbol(Token.IDENT("_spill_" + head, 0, 0), new types.IntType());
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

        insertCalleeConvention(cfg);
    }

    // assumes allocs have been completed
    public void insertCalleeConvention(CFG cfg) {
        if (cfg.isMain()) return;
        BasicBlock entry = cfg.entry();
        BasicBlock exit = cfg.exit();
        if (exit == null) return;

        // collect all registers
        Set<Integer> usedRegisters = new HashSet<>(allocs.registers.values());
        // JSR clobbers R31, so only functions that call need to save it
        boolean calls = false;
        for (BasicBlock block : cfg.blocks()) {
            for (TAC tac : block.instructions()) {
                if (tac instanceof ir.tac.Call && !tac.isEliminated()) calls = true;
            }
        }
        if (calls) usedRegisters.add(RETURN_ADDRESS_COLOR);

        // move the return value into R27
        List<TAC> exitInstrs = exit.instructions();
        Return ret = (Return) exitInstrs.get(exitInstrs.size() - 1);
        if (ret.value() instanceof Variable rv) {
            Variable r27 = pinned("_ret", rv.type(), RETURN_VALUE_COLOR);
            exitInstrs.add(exitInstrs.size() - 1, new Move(cfg.forest().nextInstrId(), r27, rv));
            ret.setValue(r27);
        }

        int at = 0;
        for (int reg : usedRegisters) {
            Variable v = pinned("_save_r" + (reg + 1), new types.IntType(), reg);
            LocalAddress slot = new LocalAddress(new Symbol(Token.IDENT("_save_r" + (reg + 1), 0, 0), v.type()));

            // save/load
            entry.instructions().add(at++, new Store(cfg.forest().nextInstrId(), v, slot));

            // restore right before return
            exitInstrs.add(exitInstrs.size() - 1, new Load(cfg.forest().nextInstrId(), v, slot));
        }
    }

    // force registers a variable to a location
    private Variable pinned(String name, types.Type type, int color) {
        Variable v = new Variable(new Symbol(Token.IDENT(name, 0, 0), type));
        allocs.registers.put(v, color);
        return v;
    }

    public Allocations allocs() {
        return allocs;
    }

    public void reset() {
        allocs = new Allocations();
        nextSlot = 0;
    }
}
