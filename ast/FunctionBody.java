package ast;

public class FunctionBody extends Node {
    
    private final DeclarationList declarations;
    private final StatementSequence statements;

    public FunctionBody(int lineNum, int charPos, DeclarationList declarations, StatementSequence statements) {
        super(lineNum, charPos);
        this.declarations = declarations;
        this.statements = statements;
    }

    public DeclarationList declarations() {
        return declarations;
    }

    public StatementSequence statements() {
        return statements;
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
