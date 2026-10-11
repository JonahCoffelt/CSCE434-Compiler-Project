package ast;

import robusta.Token;

public abstract class Node implements Visitable {

    private final int lineNum;
    private final int charPos;

    protected Node (int lineNum, int charPos) {
        this.lineNum = lineNum;
        this.charPos = charPos;
    }

    public int lineNumber () {
        return lineNum;
    }

    public int charPosition () {
        return charPos;
    }

    public String getClassInfo () {
        return this.getClass().getSimpleName();
    }

    @Override
    public String toString () {
        return this.getClass().getSimpleName();
    }

    // Some factory methods for convenience
    public static Statement newAssignment (int lineNum, int charPos, Expression dest, Token assignOp, Expression src) {
        return new Assignment(lineNum, charPos, dest, assignOp, src);
    }

    public static Expression newExpression (Expression leftSide, Token op, Expression rightSide) {
        int line = op.lineNumber();
        int pos = op.charPosition();
        return switch (op.kind()) {
            case POW -> new Power(line, pos, leftSide, op, rightSide);
            case MUL -> new Multiplication(line, pos, leftSide, op, rightSide);
            case DIV -> new Division(line, pos, leftSide, op, rightSide);
            case MOD -> new Modulo(line, pos, leftSide, op, rightSide);
            case AND -> new LogicalAnd(line, pos, leftSide, op, rightSide);
            case ADD -> new Addition(line, pos, leftSide, op, rightSide);
            case SUB -> new Subtraction(line, pos, leftSide, op, rightSide);
            case OR -> new LogicalOr(line, pos, leftSide, op, rightSide);
            case EQUAL_TO, NOT_EQUAL, LESS_THAN, LESS_EQUAL, GREATER_EQUAL, GREATER_THAN ->
                new Relation(line, pos, leftSide, op, rightSide);
            default -> throw new RuntimeException("invalid operator token: " + op);
        };
    }

    public static Expression newLiteral (Token tok) {
        int line = tok.lineNumber();
        int pos = tok.charPosition();
        return switch (tok.kind()) {
            case INT_VAL -> new IntegerLiteral(line, pos, tok);
            case FLOAT_VAL -> new FloatLiteral(line, pos, tok);
            case TRUE, FALSE -> new BoolLiteral(line, pos, tok);
            default -> throw new RuntimeException("invalid literal token: " + tok);
        };
    }
}