package ir.cfg;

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

    // globals, DCE must treat them as live at function exit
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
}
