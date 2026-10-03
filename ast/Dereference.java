package ast;

public class Dereference extends Expression {
    private final AddressOf addressOf;
    private final ArrayIndex arrayIndex;

    public Dereference(int lineNum, int charPos, AddressOf addressOf, ArrayIndex arrayIndex) {
        super(lineNum, charPos, null, null);
        this.addressOf = addressOf;
        this.arrayIndex = arrayIndex;
    }

    public AddressOf addressOf() {
        return addressOf;
    }

    public ArrayIndex arrayIndex() {
        return arrayIndex;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
