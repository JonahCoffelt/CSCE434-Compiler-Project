package ir.cfg;
import ir.tac.TAC;
import ir.tac.Variable;
import ir.tac.Value;
import ir.tac.Move;
import ir.tac.Literal;

public class IROptimizer {
    private final CFG cfg;
    private final ReachingDefinitionAnalysis reachingDefinitionAnalyzer;

    public IROptimizer(CFG cfg) {
        this.cfg = cfg;
        this.reachingDefinitionAnalyzer = new ReachingDefinitionAnalysis();
    }

    public void applyConstantPropagation() {
        reachingDefinitionAnalyzer.analyze(cfg);

        for (BasicBlock block : cfg.blocks()) {
            for (TAC tac : block.instructions()) {
                if (tac.isEliminated()) continue;

                tac.replaceUses(v -> {
                    if (!(v instanceof Variable x)) return v;

                    Value constant = null;
                    for (TAC def : tac.reachingDef()) {
                        if (def.isEliminated() || !x.equals(def.dest())) continue;

                        // every reaching def of x must be "x = <constant>"
                        if (!(def instanceof Move m) || !(m.operand() instanceof Literal)) return v;

                        if (constant == null) constant = m.operand();
                        else if (!constant.equals(m.operand())) return v;   // defs disagree
                    }
                    return constant != null ? constant : v;
                });
            }
        }
    }
}