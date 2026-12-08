package ir.cfg;

import ir.tac.Call;
import ir.tac.Jump;
import ir.tac.Load;
import ir.tac.Move;
import ir.tac.ParamAddress;
import ir.tac.Return;
import ir.tac.TAC;
import ir.tac.Value;
import ir.tac.Variable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import robusta.Symbol;
import robusta.Token;
import types.Type;

// The whole program's IR
public class CFGForest implements Iterable<CFG> {

    private final List<CFG> cfgs;
    private final Map<Symbol, CFG> bySymbol; // Symbol has no equals(), so this is by identity
    private final List<Symbol> globals;
    private CFG main;

    private int nextBlockNum;
    private int nextInstrId;
    private int nextTemp;

    public CFGForest () {
        this.cfgs = new ArrayList<>();
        this.bySymbol = new HashMap<>();
        this.globals = new ArrayList<>();
        this.main = null;
        this.nextBlockNum = 1;
        this.nextInstrId = 1;
        this.nextTemp = 1;
    }

    // CFGs
    public CFG newMain (Symbol mainSymbol) {
        if (main != null) {
            throw new IllegalStateException("main already created");
        }
        main = new CFG(this, mainSymbol, List.of(), true);
        add(main);
        return main;
    }

    public CFG newFunction (Symbol function, List<Symbol> params) {
        CFG cfg = new CFG(this, function, params, false);
        add(cfg);
        return cfg;
    }

    private void add (CFG cfg) {
        cfgs.add(cfg);
        bySymbol.put(cfg.function(), cfg);
    }

    public CFG main () {
        return main;
    }

    // the CFG for a function symbol or null
    public CFG cfgFor (Symbol function) {
        return bySymbol.get(function);
    }

    public List<CFG> cfgs () {
        return Collections.unmodifiableList(cfgs);
    }

    // orphan function elimination
    public void remove (CFG cfg) {
        if (cfg == main) {
            throw new IllegalArgumentException("cannot remove main");
        }
        cfgs.remove(cfg);
        bySymbol.remove(cfg.function());
    }

    public void addGlobal (Symbol global) {
        globals.add(global);
    }

    public List<Symbol> globals () {
        return Collections.unmodifiableList(globals);
    }

    // counters
    int nextBlockNum () {
        return nextBlockNum++;
    }

    // id for a new TAC instruction, unique across the program
    public int nextInstrId () {
        return nextInstrId++;
    }

    // new temporary "_tN"
    // start with _ to prevent collisions
    public Variable newTemp (Type type) {
        Token token = Token.IDENT("_t" + nextTemp++, 0, 0);
        return new Variable(new Symbol(token, type));
    }

    @Override
    public Iterator<CFG> iterator () {
        return cfgs().iterator();
    }

    // one Dot graph for the program, one cluster per function
    public String asDotGraph () {
        StringBuilder sb = new StringBuilder("digraph G {\n");
        for (CFG cfg : cfgs) {
            sb.append("subgraph cluster_").append(cfg.name()).append("_").append(cfg.entry().num()).append(" {\n");
            sb.append("  label=\"").append(cfg.name()).append("\";\n");
            sb.append(cfg.dotBody());
            sb.append("}\n");
        }
        return sb.append("}").toString();
    }

    public boolean applyFunctionInlining() {
        boolean changed = false;
        boolean inlined = true;

        // Repeat until nothing is inlined (inlining can turn a caller into a leaf)
        while (inlined) {
        inlined = false;

        // Loop through all tacs and find calls
        for (CFG cfg : cfgs) {
            for (BasicBlock block : cfg.blocks()) {

                for (int i = 0; i < block.instructions().size(); i++) {
                    // Get the tac
                    TAC tac = block.instructions().get(i);

                    // Skip non-calls (and calls that were already inlined)
                    if (tac.isEliminated() || !(tac instanceof Call c)) continue;

                    // Get the called CFG
                    CFG callee_cfg = cfgFor(c.function());

                    // Skip unknown functions and recursion
                    if (callee_cfg == null || callee_cfg == cfg) continue;

                    // Merge straight-line blocks so simple functions become one block
                    callee_cfg.joinBlocks();

                    // Skip if the function have multiple blocks
                    if (callee_cfg.blocks().size() != 1) continue;

                    // Skip functions that call other functions (avoids inlining mutual recursion forever)
                    boolean calls = false;
                    for (TAC instruction : callee_cfg.entry().instructions()) {
                        if (instruction instanceof Call && !instruction.isEliminated()) calls = true;
                    }
                    if (calls) continue;

                    // Copy the lines
                    List<TAC> functionInstructions = new ArrayList<>();

                    // Skip big functions: count the instructions the loop below would copy in
                    int size = 0;
                    for (TAC instruction : callee_cfg.entry().instructions()) {
                        if (instruction.isEliminated() || instruction instanceof Jump) continue;
                        if (instruction instanceof Load l && l.operand() instanceof ParamAddress) continue;
                        if (instruction instanceof Return r && (c.dest() == null || r.value() == null)) continue;
                        size++;
                    }
                    if (size > 5) continue;

                    // Callee variables -> values used in the inlined code
                    Map<Variable, Value> rename = new HashMap<>();
                    List<Value> args = new ArrayList<>();
                    for (Value arg : c.args()) args.add(arg);

                    // Modify the lines
                    for (TAC instruction : callee_cfg.entry().instructions()) {
                        // Skip eliminated
                        if (instruction.isEliminated()) continue;

                        // Returns
                        if (instruction instanceof Return r) {
                            if (c.dest() != null && r.value() != null) {
                                functionInstructions.add(new Move(nextInstrId(), c.dest(), rename.getOrDefault(r.value(), r.value())));
                            }
                            continue;
                        }

                        // Loads (params become the call's args)
                        if (instruction instanceof Load l && l.operand() instanceof ParamAddress pa) {
                            rename.put(l.dest(), args.get(pa.index()));
                            continue;
                        }

                        // Jumps
                        if (instruction instanceof Jump) continue;

                        // Everything else gets a copy with a fresh dest
                        Variable newDest = null;
                        if (instruction.dest() != null) {
                            newDest = newTemp(instruction.dest().type());
                            rename.put(instruction.dest(), newDest);
                        }
                        TAC newInstruction = instruction.copy(nextInstrId(), newDest);
                        newInstruction.replaceUses(v -> rename.getOrDefault(v, v));
                        functionInstructions.add(newInstruction);
                    }

                    // Eliminate the call and put the function body right after it
                    tac.eliminate();
                    block.instructions().addAll(i + 1, functionInstructions);
                    OptimizationLog.note(cfg, tac + "  ->  inlined " + callee_cfg.name());
                    for (TAC instruction : functionInstructions) OptimizationLog.detail(instruction.toString());

                    // Skip past the inlined instructions
                    i += functionInstructions.size();
                    changed = true;
                    inlined = true;
                }
            }
        }
        }
        return changed;
    }
}
