package ir.cfg;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import ir.tac.Call;
import ir.tac.TAC;
import robusta.Symbol;


public class OrphanFunctionElimination {
    public boolean apply(CFGForest forest) {

        // Empty function call sets
        HashSet<Symbol> calls = new HashSet<>();

        // Find all calls, repeat until no new function
        // I think this will avoid needing to keep calling this untill convergence
        boolean grew = true;
        while (grew) {
            grew = false;
            for (CFG cfg : forest) {
                // Only look inside main and functions that are already called
                if (cfg != forest.main() && !calls.contains(cfg.function())) continue;

                for (BasicBlock block : cfg.blocks()) {
                    for (TAC tac : block.instructions()) {
                        // Skip elim
                        if (tac.isEliminated()) continue;

                        // Save function calls
                        if (tac instanceof Call call) {
                            if (calls.add(call.function())) grew = true;
                        }
                    }
                }
            }
        }

        // KILL ALL ORPHANS >:)
        List<CFG> orphans = new ArrayList<>();
        for (CFG cfg : forest) {
            if (cfg != forest.main() && !calls.contains(cfg.function())) orphans.add(cfg);
        }
        for (CFG orphan : orphans) {
            OptimizationLog.note(null, "removed function " + orphan.name());
            forest.remove(orphan);
        }

        return !orphans.isEmpty();
    }
}
