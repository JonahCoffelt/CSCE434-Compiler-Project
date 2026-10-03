package ast;

public class ArrayIndex extends Expression {
    private final Expression index;
    private final AddressOf addressOf;

    public ArrayIndex(int lineNum, int charPos, Expression index, AddressOf addressOf) {
        super(lineNum, charPos, null, null);
        this.index = index;
        this.addressOf = addressOf;
    }

    public Expression index() {
        return index;
    }

    public AddressOf addressOf() {
        return addressOf;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
