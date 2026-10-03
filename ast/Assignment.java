package ast;

import robusta.Token;

public class Assignment extends Node implements Statement {

    private final Expression lhs;
    private final Expression rhs;
    private final Token assignOp;

    public Assignment(int lineNum, int charPos, Expression lhs, Token assignOp, Expression rhs) {
        super(lineNum, charPos);
        this.lhs = lhs;
        this.rhs = rhs;
        this.assignOp = assignOp;
    }

    public Expression lhs() {
        return lhs;
    }

    public Expression rhs() {
        return rhs;
    }

    public Token assignOp() {
        return assignOp;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
