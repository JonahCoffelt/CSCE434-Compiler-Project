package ast;

import java.util.ArrayList;
import java.util.Iterator;

public class StatementSequence extends Node implements Iterable<Statement> {

    private final ArrayList<Statement> statements;

    public StatementSequence(int lineNum, int charPos) {
        super(lineNum, charPos);
        this.statements = new ArrayList<>();
    }

    public StatementSequence(int lineNum, int charPos, ArrayList<Statement> statements) {
        super(lineNum, charPos);
        this.statements = statements;
    }

    @Override
    public Iterator<Statement> iterator() {
        return statements.iterator();
    }

    public void addStatement(Statement statement) {
        statements.add(statement);
    }

    public boolean empty() {
        return statements.isEmpty();
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
