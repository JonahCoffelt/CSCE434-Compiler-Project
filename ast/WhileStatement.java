package ast;

public class WhileStatement extends Node implements Statement {
    private Expression condition;
    private StatementSequence body;

    public WhileStatement(int lineNum, int charPos, Expression condition, StatementSequence body) {
        super(lineNum, charPos);
        this.condition = condition;
        this.body = body;
    }

    public Expression getCondition() {
        return condition;
    }

    public StatementSequence getBody() {
        return body;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
