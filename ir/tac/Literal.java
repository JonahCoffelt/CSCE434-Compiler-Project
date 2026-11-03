package ir.tac;

import ast.Expression;

public class Literal implements Value {

    private Expression val;

    public Literal (Expression val) {
        this.val = val;
    }

    // the AST literal class tells us the type
    @Override
    public types.Type type () {
        if (val instanceof ast.IntegerLiteral) {
            return new types.IntType();
        }
        if (val instanceof ast.FloatLiteral) {
            return new types.FloatType();
        }
        if (val instanceof ast.BoolLiteral) {
            return new types.BoolType();
        }
        throw new IllegalStateException("not a literal: " + val);
    }

    @Override
    public void accept(TACVisitor visitor) {
        visitor.visit(this);
    }
    
    // same literal kind and same lexeme
    @Override
    public boolean equals (Object o) {
        return o instanceof Literal l && val.getClass() == l.val.getClass() && toString().equals(l.toString());
    }

    @Override
    public int hashCode () {
        return 31 * val.getClass().hashCode() + toString().hashCode();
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
