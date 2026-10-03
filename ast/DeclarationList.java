package ast;

import java.util.ArrayList;
import java.util.Iterator;

public class DeclarationList extends Node implements Iterable<Declaration> {

    private final ArrayList<Declaration> declarations;

    public DeclarationList(int lineNum, int charPos, ArrayList<Declaration> declarations) {
        super(lineNum, charPos);
        this.declarations = declarations;
    }

    @Override
    public Iterator<Declaration> iterator() {
        return declarations.iterator();
    }

    public boolean empty() {
        return declarations.isEmpty();
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
