package ast;

public class DeclarationList extends Node implements Iterable<Declaration> {
    private ArrayList<Declaration> declarations;

    public DeclarationList(ArrayList<Declaration> declarations) {
        this.declarations = declarations;
    }

    @Override
    public Iterator<Declaration> iterator() {
        return declarations.iterator();
    }

    public void empty() {
        return declarations.isEmpty();
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
