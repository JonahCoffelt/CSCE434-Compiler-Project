package ir.cfg;
import code_gen.instructions.DLXInstruction;
import code_gen.instructions.Op;
import ir.tac.Add;
import ir.tac.And;
import ir.tac.Arrcpy;
import ir.tac.Assign;
import ir.tac.BinaryOp;
import ir.tac.Bra;
import ir.tac.Branch;
import ir.tac.Call;
import ir.tac.Cmp;
import ir.tac.Div;
import ir.tac.ExpressionKey;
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
import ir.tac.Store;
import ir.tac.Sub;
import ir.tac.TAC;
import ir.tac.Value;
import ir.tac.UnaryOp;
import ir.tac.Variable;
import java.util.List;
import robusta.DLX;
import robusta.Token;

public class IROptimizer {
    // every pass for the -max flag
    public static final List<String> ALL = List.of("cp", "cpp", "rlse", "dce", "cf", "cse", "inl", "ofe");

    private final CFG cfg;
    private final ReachingDefinitionAnalysis reachingDefinitionAnalyzer;
    private final LivenessAnalysis livenessAnalyzer;
    private final AvailableExpressionAnalysis availableExpressionAnalyzer;

    public IROptimizer(CFG cfg) {
        this.cfg = cfg;
        this.reachingDefinitionAnalyzer = new ReachingDefinitionAnalysis();
        this.livenessAnalyzer = new LivenessAnalysis();
        this.availableExpressionAnalyzer = new AvailableExpressionAnalysis();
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
            case "cse":
                return applyCommonSubexpressionElimination();
            case "rlse":
                return applyReduntandLoadStoreElimination();
            default:
                return false;
        }
    }

    public boolean applyConstantPropagation() {
        reachingDefinitionAnalyzer.analyze(cfg);
        boolean[] changed = {false};

        for (BasicBlock block : cfg.blocks()) {
            for (TAC tac : block.instructions()) {
                if (tac.isEliminated()) continue;
                String before = tac.toString();

                tac.replaceUses(v -> {
                    if (!(v instanceof Variable x)) return v;

                    Value constant = null;
                    for (TAC def : tac.reachingDef()) {
                        if (def.isEliminated() || !x.equals(def.dest())) continue;

                        // every reaching def of x must be "x = <constant>"
                        if (!(def instanceof Move m) || !(m.operand() instanceof Literal)) return v;

                        if (constant == null) constant = m.operand();
                        else if (!constant.equals(m.operand())) return v;
                    }
                    if (constant == null) {
                        return v;
                    }
                    changed[0] = true;
                    return constant;
                });
                if (!before.equals(tac.toString())) OptimizationLog.changed(cfg, before, tac);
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
                String before = tac.toString();

                tac.replaceUses(v -> {
                    if (!(v instanceof Variable x)) return v;

                    Value constant = null;
                    for (TAC def : tac.reachingDef()) {
                        if (def.isEliminated() || !x.equals(def.dest())) continue;

                        // every reaching def of x must be "x = <variable>"
                        if (!(def instanceof Move m) || !(m.operand() instanceof Variable)) return v;

                        if (constant == null) constant = m.operand();
                        else if (!constant.equals(m.operand())) return v;   // defs disagree
                    }
                    if (constant == null) {
                        return v;
                    }
                    changed[0] = true;
                    return constant;
                });
                if (!before.equals(tac.toString())) OptimizationLog.changed(cfg, before, tac);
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

                // never kill calls
                if (tac instanceof Call) continue;

                if (!(tac instanceof Assign a)) continue;

                // skip reads
                if (tac instanceof Read || tac instanceof ReadF || tac instanceof ReadB) continue;

                // kill if dead
                if (!tac.liveOut().contains(a.dest())) {
                    tac.eliminate();
                    OptimizationLog.eliminated(cfg, tac);
                    changed = true;
                }
            }
        }
        return changed;
    }

    public boolean applyConstantFolding() {
        boolean changed = false;
        boolean branchFolded = false;
        boolean hadExit = cfg.exit() != null;

        for (BasicBlock block : cfg.blocks()) {
            List<TAC> instrs = block.instructions();
            for (int i = 0; i < instrs.size(); i++) {
                TAC tac = instrs.get(i);
                if (tac.isEliminated()) continue;

                // branch on a constant (or a variable folded to one), remove dead branch
                if (tac instanceof Branch branch && constantOf(branch.value()) instanceof Literal lit) {
                    foldBranch(block, i, branch, lit);
                    branchFolded = true;
                    changed = true;
                    continue;
                }

                // skip instructions that cannot be constant folded
                if (!foldable(tac)) continue;

                // If both are literals
                if (tac.uses().stream().allMatch(v -> v instanceof Literal)) {
                    Literal result = foldLiterals(tac);
                    // Check that the result is possible (no div 0 etc)
                    if (result == null) continue;
                    // Apply the fold
                    instrs.set(i, new Move(tac.id(), tac.dest(), result));
                    OptimizationLog.changed(cfg, tac.toString(), instrs.get(i));
                    changed = true;
                }
                // At least one is a variable
                else {
                    Value result = foldAlgebraic(tac);
                    // Check that the result is possible (no div 0 etc)
                    if (result == null) continue;
                    // Apply the fold
                    instrs.set(i, new Move(tac.id(), tac.dest(), result));
                    OptimizationLog.changed(cfg, tac.toString(), instrs.get(i));
                    changed = true;
                }
            }
        }

        // drop the code that can no longer run
        if (branchFolded) {
            cfg.pruneUnreachable();
            // removed branches leave straight chains of blocks behind: merge them
            cfg.joinBlocks();
            cfg.computeDominators();
            cfg.computeDominanceFrontier();
            if (hadExit && cfg.exit() == null) {
                System.err.println("Warning: infinite loop in " + cfg.name() + ".");
            }
        }
        return changed;
    }

    private void foldBranch(BasicBlock block, int i, Branch branch, Literal lit) {
        int value = switch (lit.toString()) {
            case "true" -> 1;
            case "false" -> 0;
            default -> Integer.parseInt(lit.toString());
        };

        if (branch.cond().test(value)) {
            BasicBlock fall = block.fallThrough();
            block.instructions().set(i, new Bra(branch.id(), branch.target()));
            OptimizationLog.changed(cfg, branch.toString(), block.instructions().get(i));
            if (fall != null) {
                cfg.removeEdge(block, fall);
            }
        } else {
            branch.eliminate();
            OptimizationLog.eliminated(cfg, branch);
            cfg.removeEdge(block, branch.target());
        }
    }

    // v if it is a literal, the literal of v's only definition if that is "v = move <literal>", else null
    private Value constantOf(Value v) {
        if (!(v instanceof Variable x)) return v;
        TAC only = null;
        for (BasicBlock block : cfg.blocks()) {
            for (TAC def : block.instructions()) {
                if (def.isEliminated() || !x.equals(def.dest())) continue;
                if (only != null) return null;
                only = def;
            }
        }
        return only instanceof Move m && m.operand() instanceof Literal ? m.operand() : null;
    }

    // Folds tac with two literal operands
    private Literal foldLiterals(TAC tac) {
        List<Value> ops = tac.uses();
        boolean ints = ops.stream().allMatch(v -> v.type() instanceof types.IntType);
        boolean bools = ops.stream().allMatch(v -> v.type() instanceof types.BoolType);
        boolean floats = ops.stream().allMatch(v -> v.type() instanceof types.FloatType);

        if (ints && ops.size() == 2) {
            int l = Integer.parseInt(ops.get(0).toString());
            int r = Integer.parseInt(ops.get(1).toString());
            if (tac instanceof Add) return intLiteral(l + r);
            if (tac instanceof Sub) return intLiteral(l - r);
            if (tac instanceof Mul) return intLiteral(l * r);
            if (tac instanceof Div) return r == 0 ? null : intLiteral(l / r);
            if (tac instanceof Mod) return r == 0 ? null : intLiteral(l % r);
            // POW halts on negative operands so those are left for runtime
            if (tac instanceof Pow) return l < 0 || r < 0 ? null : intLiteral((int) Math.round(Math.pow(l, r)));
            if (tac instanceof Cmp) return intLiteral(Integer.compare(l, r));
        }

        if (floats && ops.size() == 2) {
            float l = runtimeFloat(Float.parseFloat(ops.get(0).toString()));
            float r = runtimeFloat(Float.parseFloat(ops.get(1).toString()));
            if (tac instanceof Add) return floatLiteral(l + r);
            if (tac instanceof Sub) return floatLiteral(l - r);
            if (tac instanceof Mul) return floatLiteral(l * r);
            if (tac instanceof Div) return floatLiteral(l / r);
            if (tac instanceof Mod) return floatLiteral(l % r);
            // fCMP treats values closer than EPS as equal
            if (tac instanceof Cmp) {
                float diff = l - r;
                return intLiteral(diff <= -DLX.EPS ? -1 : diff >= DLX.EPS ? 1 : 0);
            }
            // DLX has no float pow instruction so pow is not folded
        }

        if (bools) {
            boolean l = Boolean.parseBoolean(ops.get(0).toString());
            if (tac instanceof Not) return boolLiteral(!l);
            if (ops.size() == 2) {
                boolean r = Boolean.parseBoolean(ops.get(1).toString());
                if (tac instanceof And) return boolLiteral(l && r);
                if (tac instanceof Or) return boolLiteral(l || r);
                if (tac instanceof Cmp) return intLiteral(Boolean.compare(l, r));
            }
        }
        return null;
    }

    // Fold rules with at least one variable
    private Value foldAlgebraic(TAC tac) {
        List<Value> ops = tac.uses();
        if (ops.size() != 2) return null;
        Value l = ops.get(0);
        Value r = ops.get(1);
        boolean same = l.equals(r);

        // ints only, floats have NaN and infinity
        if (ops.stream().allMatch(v -> v.type() instanceof types.IntType)) {
            // x * 0 = 0, x * 1 = x
            if (tac instanceof Mul) {
                if (isZero(l) || isZero(r)) return intLiteral(0);
                if (isLit(l, "1")) return r;
                if (isLit(r, "1")) return l;
            }
            // x + 0 = x
            if (tac instanceof Add) {
                if (isZero(l)) return r;
                if (isZero(r)) return l;
            }
            // x - 0 = x, x - x = 0
            if (tac instanceof Sub) {
                if (isZero(r)) return l;
                if (same) return intLiteral(0);
            }
            // x / x = 1, x / 1 = x, 0 / x = 0
            if (tac instanceof Div) {
                if (same) return intLiteral(1);
                if (isLit(r, "1")) return l;
                if (isZero(l)) return intLiteral(0);
            }
            // x % x = 0, 0 % x = 0
            if (tac instanceof Mod) {
                if (same || isZero(l)) return intLiteral(0);
            }
            // x ^ 0 = 1, x ^ 1 = x, 1 ^ x = 1
            if (tac instanceof Pow) {
                if (isZero(r) || isLit(l, "1")) return intLiteral(1);
                if (isLit(r, "1")) return l;
            }
            // cmp x x = 0
            if (tac instanceof Cmp && same) return intLiteral(0);
        }

        if (ops.stream().allMatch(v -> v.type() instanceof types.BoolType)) {
            // x and false = false, x and true = x, x and x = x
            if (tac instanceof And) {
                if (isLit(l, "false") || isLit(r, "false")) return boolLiteral(false);
                if (isLit(l, "true")) return r;
                if (isLit(r, "true")) return l;
                if (same) return l;
            }
            // x or true = true, x or false = x, x or x = x
            if (tac instanceof Or) {
                if (isLit(l, "true") || isLit(r, "true")) return boolLiteral(true);
                if (isLit(l, "false")) return r;
                if (isLit(r, "false")) return l;
                if (same) return l;
            }
        }

        return null;
    }

    private boolean isZero(Value v) {
        return isLit(v, "0");
    }

    private boolean isLit(Value v, String lexeme) {
        return v instanceof Literal && v.toString().equals(lexeme);
    }

    private Literal intLiteral(int value) {
        return new Literal(new ast.IntegerLiteral(0, 0, Token.INT_VAL(value, 0, 0)));
    }

    private Literal boolLiteral(boolean value) {
        return new Literal(new ast.BoolLiteral(0, 0, new Token(String.valueOf(value), 0, 0)));
    }

    // null when an FP16 immediate cannot hold the value exactly, which covers NaN and infinity from zero divisors
    private Literal floatLiteral(float value) {
        if (!Float.isFinite(value) || runtimeFloat(value) != value) return null;
        return new Literal(new ast.FloatLiteral(0, 0, Token.FLOAT_VAL(value, 0, 0)));
    }

    // the emitter loads float literals as FP16 immediates so this is the value DLX actually sees
    private float runtimeFloat(float value) {
        int half = DLXInstruction.floatOp(Op.FADDI, 0, 0, value).getByteCode() & 0xFFFF;
        return halfToFloat(half);
    }

    // decodes FP16 bits to a float since Float.float16ToFloat needs JDK 20
    private static float halfToFloat(int half) {
        int sign = (half & 0x8000) << 16;
        int exp = (half >>> 10) & 0x1F;
        int mant = half & 0x3FF;
        if (exp == 0x1F) return Float.intBitsToFloat(sign | 0x7F800000 | mant << 13);
        if (exp == 0) {
            // subnormal half is mant times 2 to the minus 24
            float sub = mant * 0x1p-24f;
            return sign != 0 ? -sub : sub;
        }
        return Float.intBitsToFloat(sign | (exp + 112) << 23 | mant << 13);
    }

    public boolean applyCommonSubexpressionElimination() {
        availableExpressionAnalyzer.analyze(cfg);
        boolean changed = false;

        for (BasicBlock block : cfg.blocks()) {
            List<TAC> instrs = block.instructions();
            for (int i = 0; i < instrs.size(); i++) {
                TAC tac = instrs.get(i);
                if (tac.isEliminated()) continue;
                if (!(tac instanceof BinaryOp b)) continue;

                // the expression must be available on every path in
                ExpressionKey key = new ExpressionKey(b);
                if (!tac.availableIn().contains(key)) continue;

                Variable earlier = earlierResult(block, i, key);
                if (earlier == null) continue;

                // dest = move <earlier result>, cp/dce clean up the rest
                instrs.set(i, new Move(tac.id(), b.dest(), earlier));
                OptimizationLog.changed(cfg, tac.toString(), instrs.get(i));
                changed = true;
            }
        }
        return changed;
    }

    // dest of an instruction computing key that runs before position i of block, or null
    // SSA operands never change, so any dominating computation holds the same value
    private Variable earlierResult(BasicBlock block, int i, ExpressionKey key) {
        for (BasicBlock other : cfg.blocks()) {
            // only blocks that dominate this one (the set includes the block itself)
            if (!block.dominatees().contains(other)) continue;

            List<TAC> instrs = other.instructions();
            int end = other == block ? i : instrs.size();
            for (int j = 0; j < end; j++) {
                TAC def = instrs.get(j);
                if (def.isEliminated() || !(def instanceof BinaryOp d)) continue;
                if (key.equals(new ExpressionKey(d))) return d.dest();
            }
        }
        return null;
    }

    // moves are already folded, and loads read memory
    private boolean foldable(TAC tac) {
        if (!(tac instanceof BinaryOp || tac instanceof UnaryOp)) return false;
        if (tac instanceof Move || tac instanceof Load) return false;
        return true;
    }

    public boolean applyReduntandLoadStoreElimination() {
        boolean changed = false;
        for (BasicBlock block : cfg.blocks()) { 
            List<TAC> instrs = block.instructions();
            for (int i = 0; i < instrs.size(); i++) {
                TAC tac = instrs.get(i);
                if (tac.isEliminated()) continue;
                if (!(tac instanceof Store s)) continue;

                for (int j = i - 1; j >= 0; j--) {
                    TAC prev = instrs.get(j);
                    if (prev.isEliminated()) continue;
                    if (prev instanceof Load l && l.dest().equals(s.value())) {
                        if (l.operand().equals(s.address())) { s.eliminate(); OptimizationLog.eliminated(cfg, s); changed = true; }
                        break;
                    }

                    // If we hit any of these, we dont know if the load is redundant
                    if (prev instanceof Call || prev instanceof Arrcpy || (prev instanceof Store p && p.address().equals(s.address()))) break;
                }
            }
        } 
        return changed;
    }
}
