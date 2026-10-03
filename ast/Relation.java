package ast;

import robusta.Token;

public class Relation extends BinaryExpression {

    public Relation(int lineNum, int charPos, Expression lhs, Token operator, Expression rhs) {
        super(lineNum, charPos, lhs, operator, rhs);

        if (
            operator.kind() != Token.Kind.EQUAL_TO && 
            operator.kind() != Token.Kind.NOT_EQUAL && 
            operator.kind() != Token.Kind.LESS_THAN && 
            operator.kind() != Token.Kind.LESS_EQUAL && 
            operator.kind() != Token.Kind.GREATER_EQUAL && 
            operator.kind() != Token.Kind.GREATER_THAN
        ) {
            throw new RuntimeException("Relation operator is not a valid relation operator: " + operator);
        }
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
