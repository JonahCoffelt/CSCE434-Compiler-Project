package ast;

import robusta.Symbol;

public class VariableDeclaration extends Declaration {

    public VariableDeclaration(int lineNum, int charPos, Symbol symbol) {
        super(lineNum, charPos, symbol);
    }

    public VariableDeclaration (Symbol symbol) {
        super(symbol.token().lineNumber(), symbol.token().charPosition(), symbol);
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
