package ast;

public abstract class Expression extends Node {

    private final Expression lhs;
    private final Expression rhs;

    protected Expression(
        int lineNum, 
        int charPos, 
        Expression lhs, 
        Expression rhs
    ) {
        super(lineNum, charPos);
        this.lhs = lhs;
        this.rhs = rhs;
    }

    public Expression lhs() {
        return lhs;
    }

    public Expression rhs() {
        return rhs;
    }
}