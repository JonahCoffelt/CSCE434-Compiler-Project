package ast;

import robusta.Symbol;

public class Computation extends Node {

    private final Symbol main;
    private final DeclarationList vars;
    private final DeclarationList funcs;
    private final StatementSequence mainSeq;

    public Computation(
        int lineNum, 
        int charPos, 
        Symbol main, 
        DeclarationList vars, 
        DeclarationList funcs,
        StatementSequence mainSeq
    ) {
        super(lineNum, charPos);
        this.main = main;
        this.vars = vars;
        this.funcs = funcs;
        this.mainSeq = mainSeq;
    }

    public Symbol main() {
        return main;
    }

    public DeclarationList variables() {
        return vars;
    }

    public DeclarationList functions() {
        return funcs;
    }

    public StatementSequence mainStatementSequence() {
        return mainSeq;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}