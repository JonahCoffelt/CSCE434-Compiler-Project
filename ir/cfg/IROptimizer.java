package ir.cfg;
import ir.tac.Call;
import ir.tac.Literal;
import ir.tac.Move;
import ir.tac.TAC;
import ir.tac.Value;
import ir.tac.Variable;
import java.util.List;

public class IROptimizer {
    // every pass for the -max flag
    public static final List<String> ALL = List.of("cp", "cpp");

    private final CFG cfg;
    private final ReachingDefinitionAnalysis reachingDefinitionAnalyzer;

    public IROptimizer(CFG cfg) {
        this.cfg = cfg;
        this.reachingDefinitionAnalyzer = new ReachingDefinitionAnalysis();
    }

    // runs a single IR optimization
    public boolean apply(String opt) {
        switch (opt) {
            case "cp":
                return applyConstantPropagation();
            case "cpp":
                return applyCopyPropagation();
            default:
                // unimplemented passes are skipped
                return false;
        }
    }

    public boolean applyConstantPropagation() {
        reachingDefinitionAnalyzer.analyze(cfg);
        boolean[] changed = {false};

        for (BasicBlock block : cfg.blocks()) {
            for (TAC tac : block.instructions()) {
                if (tac.isEliminated()) continue;

                tac.replaceUses(v -> {
                    if (!(v instanceof Variable x)) return v;
                    if (clobbered(x, tac)) return v;

                    Value constant = null;
                    for (TAC def : tac.reachingDef()) {
                        if (def.isEliminated() || !x.equals(def.dest())) continue;

                        // every reaching def of x must be "x = <constant>"
                        if (!(def instanceof Move m) || !(m.operand() instanceof Literal)) return v;

                        if (constant == null) constant = m.operand();
                        else if (!constant.equals(m.operand())) return v;   // defs disagree
                    }
                    if (constant == null) {
                        return v;
                    }
                    changed[0] = true;
                    return constant;
                });
            }
        }
        return changed[0];
    }

    public boolean applyCopyPropagation() {
        reachingDefinitionAnalyzer.analyze(cfg);
        boolean[] changed = {false};

        for (BasicBlock block : cfg.blocks()) {
            for (TAC tac : block.instructions()) {
                if (tac.isEliminated()) continue;

                tac.replaceUses(v -> {
                    if (!(v instanceof Variable x)) return v;
                    if (clobbered(x, tac)) return v;

                    Value constant = null;
                    for (TAC def : tac.reachingDef()) {
                        if (def.isEliminated() || !x.equals(def.dest())) continue;

                        // every reaching def of x must be "x = <variable>"
                        if (!(def instanceof Move m) || !(m.operand() instanceof Variable y)) return v;
                        if (clobbered(y, tac)) return v;

                        if (constant == null) constant = m.operand();
                        else if (!constant.equals(m.operand())) return v;   // defs disagree
                    }
                    if (constant == null) {
                        return v;
                    }
                    changed[0] = true;
                    return constant;
                });
            }
        }
        return changed[0];
    }

    // a call may have changed global x before tac
    private boolean clobbered(Variable x, TAC tac) {
        if (!cfg.forest().globals().contains(x.symbol())) return false;
        for (TAC c : tac.reachingDef()) {
            if (!(c instanceof Call)) continue;
            if (x.def() <= 0) return true;
            for (TAC d : c.reachingDef()) {
                if (x.equals(d.dest())) return true;
            }
        }
        return false;
    }
}
