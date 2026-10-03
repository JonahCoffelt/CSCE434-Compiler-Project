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
        throw new RuntimeException("implement newAssignment factory method");
    }

    public static Expression newExpression (Expression leftSide, Token op, Expression rightSide) {
        throw new RuntimeException("implement newExpression factory method");
    }

    public static Expression newLiteral (Token tok) {
        return switch (tok.kind()) {
            case INT -> new IntegerLiteral(tok.lineNumber(), tok.charPosition(), tok);
            case FLOAT -> new FloatLiteral(tok.lineNumber(), tok.charPosition(), tok);
            case BOOL -> new BoolLiteral(tok.lineNumber(), tok.charPosition(), tok);
            default -> throw new RuntimeException("invalid literal token: " + tok);
        };
    }
}