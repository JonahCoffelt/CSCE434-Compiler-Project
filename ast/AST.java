package ast;

import ast.PrettyPrinter;

public class AST {

    // TODO: Create AST structure of your choice
    private Computation computation;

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