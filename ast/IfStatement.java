package ast;

public class IfStatement extends Node implements Statement {

    private final Expression expression;
    private final StatementSequence statementSequence;
    private final StatementSequence elseStatementSequence;

    public IfStatement(int lineNum, int charPos, Expression expression, StatementSequence statementSequence, StatementSequence elseStatementSequence) {
        super(lineNum, charPos);
        this.expression = expression;
        this.statementSequence = statementSequence;
        this.elseStatementSequence = elseStatementSequence;
    }

    public IfStatement(int lineNum, int charPos, Expression expression, StatementSequence statementSequence) {
        super(lineNum, charPos);
        this.expression = expression;
        this.statementSequence = statementSequence;
        this.elseStatementSequence = null;
    }

    public Expression expression() {
        return expression;
    }

    public StatementSequence statementSequence() {
        return statementSequence;
    }

    public StatementSequence elseStatementSequence() {
        return elseStatementSequence;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
