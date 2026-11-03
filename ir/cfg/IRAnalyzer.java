package ir.cfg;

public interface IRAnalyzer {

    public void analyze(CFG cfg);

    private void BFS(CFG cfg);
    private void gen(TAC tac);
    private void kill(TAC tac);
    private boolean merge(BasicBlock block);
}
