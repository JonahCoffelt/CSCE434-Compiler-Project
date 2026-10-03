package ast;

public class AST {

    private final Computation computation;

    public AST(Computation computation) {
        this.computation = computation;
    }

    public Computation getComputation() {
        return computation;
    }

    public String printPreOrder() {
        PrettyPrinter printer = new PrettyPrinter();
        computation.accept(printer);
        return printer.toString();
    }
}