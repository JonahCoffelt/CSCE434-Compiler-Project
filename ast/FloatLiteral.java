package ast;

import robusta.Symbol;

public class FloatLiteral extends Expression {

    private final Symbol symbol;

    public FloatLiteral(int lineNum, int charPos, Symbol symbol) {
        super(lineNum, charPos, null, null);
        this.symbol = symbol;
    }
    
    public Symbol symbol() {
        return symbol;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
