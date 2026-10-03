package ast;

public abstract class Literal extends Expression {

    public Literal(int lineNum, int charPos) {
        super(lineNum, charPos);
    }
}
