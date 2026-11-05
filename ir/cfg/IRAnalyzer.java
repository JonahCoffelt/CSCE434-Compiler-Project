package ir.cfg;
import ir.tac.TAC;

public interface IRAnalyzer {
    void analyze(CFG cfg);

    void BFS(CFG cfg);
    void gen(TAC tac);
    void kill(TAC tac);
    boolean merge(BasicBlock block);
}