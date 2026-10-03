package ast;

import robusta.Symbol;

public class VariableDeclaration extends Declaration {

    public VariableDeclaration(int lineNum, int charPos, Symbol symbol) {
        super(lineNum, charPos, symbol);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
