package ast;

public abstract class Expression extends Node {

    protected Expression(int lineNum, int charPos) {
        super(lineNum, charPos);
    }
}