package ast;

import robusta.Symbol;

public class FunctionDeclaration extends Declaration {

    private final FunctionBody body;

    // NOTE what is function type?
    public FunctionDeclaration(int lineNum, int charPos, Symbol symbol, FunctionBody body) {
        super(lineNum, charPos, symbol);
        this.body = body;
    }

    public FunctionBody body() {
        return body;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
