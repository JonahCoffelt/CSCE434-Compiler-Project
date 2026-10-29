package ir.tac;

import ast.Expression;

public class Literal implements Value {

    private Expression val;

    public Literal (Expression val) {
        this.val = val;
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
    
    @Override
    public String toString () {
        // ast literals expose their token
        if (val instanceof ast.Literal literal) {
            return literal.token().lexeme();
        }
        return "LiteralValueError";
    }
}
