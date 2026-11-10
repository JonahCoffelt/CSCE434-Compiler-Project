package ir.cfg;
import ir.tac.Add;
import ir.tac.And;
import ir.tac.Assign;
import ir.tac.BinaryOp;
import ir.tac.Call;
import ir.tac.Cmp;
import ir.tac.Div;
import ir.tac.Literal;
import ir.tac.Load;
import ir.tac.Mod;
import ir.tac.Move;
import ir.tac.Mul;
import ir.tac.Not;
import ir.tac.Or;
import ir.tac.Pow;
import ir.tac.Read;
import ir.tac.ReadB;
import ir.tac.ReadF;
import ir.tac.Sub;
import ir.tac.TAC;
import ir.tac.Value;
import ir.tac.UnaryOp;
import ir.tac.Variable;
import java.util.List;
import robusta.Token;

public class IROptimizer {
    // every pass for the -max flag
    public static final List<String> ALL = List.of("cp", "cpp", "dce", "cf");

    private final CFG cfg;
    private final ReachingDefinitionAnalysis reachingDefinitionAnalyzer;
    private final LivenessAnalysis livenessAnalyzer;

    public IROptimizer(CFG cfg) {
        this.cfg = cfg;
        this.reachingDefinitionAnalyzer = new ReachingDefinitionAnalysis();
        this.livenessAnalyzer = new LivenessAnalysis();
    }

    // runs a single IR optimization
    public boolean apply(String opt) {
        switch (opt) {
            case "cp":
                return applyConstantPropagation();
            case "cpp":
                return applyCopyPropagation();
            case "dce":
                return applyDeadCodeElimination();
            case "cf":
                return applyConstantFolding();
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

    public boolean applyDeadCodeElimination() {
        livenessAnalyzer.analyze(cfg);
        boolean changed = false;

        for (BasicBlock block : cfg.blocks()) {
            for (TAC tac : block.instructions()) {
                if (tac.isEliminated()) continue;
                if (!(tac instanceof Assign a)) continue;

                // skip reads
                if (tac instanceof Read || tac instanceof ReadF || tac instanceof ReadB) continue;

                // dont kill globals
                if (cfg.forest().globals().contains(a.dest().symbol())) continue;

                // kill if dead
                if (!tac.liveOut().contains(a.dest())) {
                    tac.eliminate();
                    changed = true;
                }
            }
        }
        return changed;
    }

    public boolean applyConstantFolding() {
        boolean changed = false;

        for (BasicBlock block : cfg.blocks()) {
            List<TAC> instrs = block.instructions();
            for (int i = 0; i < instrs.size(); i++) {
                TAC tac = instrs.get(i);
                if (tac.isEliminated()) continue;

                // skip instructions that cannot be constant folded
                if (!foldable(tac)) continue;

                Literal result = fold(tac);
                if (result == null) continue;

                // dest = <constant>, keeps the id so SSA names stay the same
                instrs.set(i, new Move(tac.id(), tac.dest(), result));
                changed = true;
            }
        }
        return changed;
    }

    // evaluates tac on its literal operands, or null to leave it alone
    // only ints and bools: float literals are half precision in the interpreter
    private Literal fold(TAC tac) {
        List<Value> ops = tac.uses();
        boolean ints = ops.stream().allMatch(v -> v.type() instanceof types.IntType);
        boolean bools = ops.stream().allMatch(v -> v.type() instanceof types.BoolType);

        if (ints && ops.size() == 2) {
            int l = Integer.parseInt(ops.get(0).toString());
            int r = Integer.parseInt(ops.get(1).toString());
            if (tac instanceof Add) return intLiteral(l + r);
            if (tac instanceof Sub) return intLiteral(l - r);
            if (tac instanceof Mul) return intLiteral(l * r);
            if (tac instanceof Div) return r == 0 ? null : intLiteral(l / r);
            if (tac instanceof Mod) return r == 0 ? null : intLiteral(l % r);
            if (tac instanceof Pow) return intLiteral((int) Math.pow(l, r));
            if (tac instanceof Cmp) return intLiteral(Integer.compare(l, r));
        }

        if (bools) {
            boolean l = Boolean.parseBoolean(ops.get(0).toString());
            if (tac instanceof Not) return boolLiteral(!l);
            if (ops.size() == 2) {
                boolean r = Boolean.parseBoolean(ops.get(1).toString());
                if (tac instanceof And) return boolLiteral(l && r);
                if (tac instanceof Or) return boolLiteral(l || r);
            }
        }
        return null;
    }

    private Literal intLiteral(int value) {
        return new Literal(new ast.IntegerLiteral(0, 0, Token.INT_VAL(value, 0, 0)));
    }

    private Literal boolLiteral(boolean value) {
        return new Literal(new ast.BoolLiteral(0, 0, new Token(String.valueOf(value), 0, 0)));
    }

    // moves are already folded, and loads read memory
    private boolean foldable(TAC tac) {
        if (!(tac instanceof BinaryOp || tac instanceof UnaryOp)) return false;
        if (tac instanceof Move || tac instanceof Load) return false;
        return tac.uses().stream().allMatch(v -> v instanceof Literal);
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
