package ast;

import java.util.ArrayList;
import java.util.Iterator;

public class DeclarationList extends Node implements Iterable<Declaration> {

    private final ArrayList<Declaration> declarations;

    public DeclarationList(int lineNum, int charPos) {
        super(lineNum, charPos);
        this.declarations = new ArrayList<>();
    }

    public DeclarationList(int lineNum, int charPos, ArrayList<Declaration> declarations) {
        super(lineNum, charPos);
        this.declarations = declarations;
    }

    @Override
    public Iterator<Declaration> iterator() {
        return declarations.iterator();
    }

    public void addDeclaration(Declaration declaration) {
        declarations.add(declaration);
    }

    public void extend(DeclarationList other) {
        declarations.addAll(other.declarations);
    }

    public boolean empty() {
        return declarations.isEmpty();
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
