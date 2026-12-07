package ir.cfg;

import ir.tac.TAC;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Records every transformation made by the optimizations (written to record_<test>_<passes>.txt)
// Rounds and passes with no changes are left out
public class OptimizationLog {

    private static final Map<String, String> NAMES = Map.of(
        "cp", "Constant Propagation",
        "cpp", "Copy Propagation",
        "rlse", "Redundant Load/Store Elimination",
        "dce", "Dead Code Elimination",
        "cf", "Constant Folding",
        "cse", "Common Subexpression Elimination",
        "inl", "Function Inlining",
        "ofe", "Orphan Function Elimination"
    );

    private static final String RULE = "=".repeat(20);

    private static StringBuilder out; // null when not recording
    private static List<String> passes = List.of();
    private static final Map<String, Integer> counts = new HashMap<>();
    private static int round;
    private static int roundsWithChanges;
    private static boolean roundPrinted;
    private static String pass;
    private static boolean passPrinted;

    // begin a new record
    public static void start (String source, List<String> passes, String mode) {
        out = new StringBuilder();
        OptimizationLog.passes = passes;
        counts.clear();
        round = 0;
        roundsWithChanges = 0;
        pass = null;
        out.append("Optimization record: ").append(source).append('\n');
        out.append("Passes: ").append(String.join(" ", passes)).append('\n');
        if (mode != null) {
            out.append("Mode: ").append(mode).append('\n');
        }
    }

    public static void startRound () {
        round++;
        roundPrinted = false;
    }

    public static void startPass (String opt) {
        pass = opt;
        passPrinted = false;
    }

    // "[fn] before  ->  after"
    public static void changed (CFG cfg, String before, TAC after) {
        entry(cfg, before + "  ->  " + after);
    }

    // "[fn] tac  eliminated"
    public static void eliminated (CFG cfg, TAC tac) {
        entry(cfg, tac + "  eliminated");
    }

    // "[fn] text", or just "text" when cfg is null
    public static void note (CFG cfg, String text) {
        entry(cfg, text);
    }

    // extra indented line under the previous entry (not counted)
    public static void detail (String text) {
        if (out == null || pass == null) return;
        out.append("        ").append(text).append('\n');
    }

    private static void entry (CFG cfg, String text) {
        // only record while a pass is running (not during IR generation or codegen)
        if (out == null || pass == null) return;

        if (!roundPrinted) {
            out.append('\n').append(RULE).append(" Round ").append(round).append(' ').append(RULE).append('\n');
            roundPrinted = true;
            roundsWithChanges++;
        }
        if (!passPrinted) {
            out.append('\n').append("--- ").append(NAMES.getOrDefault(pass, pass)).append(" (").append(pass).append(") ---\n");
            passPrinted = true;
        }
        out.append("  ");
        if (cfg != null) {
            out.append('[').append(cfg.name()).append("] ");
        }
        out.append(text).append('\n');
        counts.merge(pass, 1, Integer::sum);
    }

    // stop recording and return the full text with a summary
    public static String finish (int liveBefore, int liveAfter) {
        if (out == null) return "";
        out.append('\n').append(RULE).append(" Summary ").append(RULE).append('\n');
        out.append("Rounds with changes: ").append(roundsWithChanges).append('\n');
        if (counts.isEmpty()) {
            out.append("No transformations\n");
        } else {
            StringBuilder line = new StringBuilder();
            // in run order, only passes that changed something
            for (String opt : passes) {
                if (!counts.containsKey(opt)) continue;
                if (line.length() > 0) line.append(" | ");
                line.append(opt).append(' ').append(counts.get(opt));
            }
            out.append(line).append('\n');
        }
        out.append("Live instructions: ").append(liveBefore).append(" -> ").append(liveAfter).append('\n');

        String text = out.toString();
        out = null;
        pass = null;
        return text;
    }
}
