package ast;

public class RepeatStatement extends Node implements Statement {

    private final Expression expression;
    private final StatementSequence statementSequence;

    public RepeatStatement(int lineNum, int charPos, Expression expression, StatementSequence statementSequence) {
        super(lineNum, charPos);
        this.expression = expression;
        this.statementSequence = statementSequence;
    }

    public Expression expression() {
        return expression;
    }

    public StatementSequence statementSequence() {
        return statementSequence;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
