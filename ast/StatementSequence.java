package ast;

import java.util.ArrayList;
import java.util.Iterator;

public class StatementSequence extends Node implements Iterable<Statement> {

    private final ArrayList<Statement> statements;

    public StatementSequence(int lineNum, int charPos, ArrayList<Statement> statements) {
        super(lineNum, charPos);
        this.statements = statements;
    }

    @Override
    public Iterator<Statement> iterator() {
        return statements.iterator();
    }

    public boolean empty() {
        return statements.isEmpty();
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
