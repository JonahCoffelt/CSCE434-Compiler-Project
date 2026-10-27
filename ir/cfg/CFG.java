package ir.cfg;

// Control flow graph for a program; genIR returns one of these
public class CFG {

    private final BasicBlock entry;

    public CFG (BasicBlock entry) {
        this.entry = entry;
    }

    public BasicBlock entry () {
        return entry;
    }

    public String asDotGraph () {
        CFGPrinter printer = new CFGPrinter();
        entry.accept(printer);
        entry.resetVisited();
        return "digraph G {\n" + printer.result() + "}";
    }
}
