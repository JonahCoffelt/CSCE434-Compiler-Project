package ast;

import java.util.List;
import robusta.Symbol;

public class FunctionDeclaration extends Declaration {

    // formal parameters
    private final List<Symbol> params; 
    private final FunctionBody body;

    // NOTE what is function type?
    public FunctionDeclaration(int lineNum, int charPos, Symbol symbol, List<Symbol> params, FunctionBody body) {
        super(lineNum, charPos, symbol);
        this.params = params;
        this.body = body;
    }

    public List<Symbol> params() {
        return params;
    }

    public FunctionBody body() {
        return body;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
