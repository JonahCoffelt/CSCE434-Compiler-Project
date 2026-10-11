package types;

import ast.*;
import robusta.Symbol;

public class TypeChecker implements NodeVisitor {

    private StringBuilder errorBuffer;
    private Symbol currentFunction;

    /* 
     * Useful error strings:
     *
     * "Call with args " + argTypes + " matches no function signature."
     * "Call with args " + argTypes + " matches multiple function signatures."
     * 
     * "IfStat requires relation condition not " + cond.getClass() + "."
     * "WhileStat requires relation condition not " + cond.getClass() + "."
     * "RepeatStat requires relation condition not " + cond.getClass() + "."
     * 
     * "Function " + currentFunction.name() + " returns " + statRetType + " instead of " + funcRetType + "."
     * 
     * "Variable " + var.name() + " has invalid type " + var.type() + "."
     * "Array " + var.name() + " has invalid base type " + baseType + "."
     * 
     * "Function " + currentFunction.name() + " has a void arg at pos " + i + "."
     * "Function " + currentFunction.name() + " has an error in arg at pos " + i + ": " + ((ErrorType) t).message())
     * "Not all paths in function " + currentFunction.name() + " return."
     */

    public TypeChecker () {
        errorBuffer = new StringBuilder();
    }

    // main entry
    public boolean check (AST ast) {
        if (ast == null) {
            return false;
        }
        errorBuffer = new StringBuilder();
        ast.getComputation().accept(this);
        return !hasError();
    }

    private void reportError (int lineNum, int charPos, String message) {
        errorBuffer.append("TypeError(" + lineNum + "," + charPos + ")");
        errorBuffer.append("[" + message + "]" + "\n");
    }

    public boolean hasError () {
        return errorBuffer.length() != 0;
    }

    public String errorReport () {
        return errorBuffer.toString();
    }

    @Override
    public void visit (Computation node) {
        throw new RuntimeException("implement visit (Computation)");
    }

    // TODO all of these for type checking :(
    @Override public void visit (BoolLiteral node) { throw unimplemented(node); }
    @Override public void visit (IntegerLiteral node) { throw unimplemented(node); }
    @Override public void visit (FloatLiteral node) { throw unimplemented(node); }
    @Override public void visit (AddressOf node) { throw unimplemented(node); }
    @Override public void visit (ArrayIndex node) { throw unimplemented(node); }
    @Override public void visit (Dereference node) { throw unimplemented(node); }
    @Override public void visit (LogicalNot node) { throw unimplemented(node); }
    @Override public void visit (Power node) { throw unimplemented(node); }
    @Override public void visit (Multiplication node) { throw unimplemented(node); }
    @Override public void visit (Division node) { throw unimplemented(node); }
    @Override public void visit (Modulo node) { throw unimplemented(node); }
    @Override public void visit (LogicalAnd node) { throw unimplemented(node); }
    @Override public void visit (Addition node) { throw unimplemented(node); }
    @Override public void visit (Subtraction node) { throw unimplemented(node); }
    @Override public void visit (LogicalOr node) { throw unimplemented(node); }
    @Override public void visit (Relation node) { throw unimplemented(node); }
    @Override public void visit (Assignment node) { throw unimplemented(node); }
    @Override public void visit (ArgumentList node) { throw unimplemented(node); }
    @Override public void visit (FunctionCall node) { throw unimplemented(node); }
    @Override public void visit (IfStatement node) { throw unimplemented(node); }
    @Override public void visit (WhileStatement node) { throw unimplemented(node); }
    @Override public void visit (RepeatStatement node) { throw unimplemented(node); }
    @Override public void visit (ReturnStatement node) { throw unimplemented(node); }
    @Override public void visit (StatementSequence node) { throw unimplemented(node); }
    @Override public void visit (VariableDeclaration node) { throw unimplemented(node); }
    @Override public void visit (FunctionBody node) { throw unimplemented(node); }
    @Override public void visit (FunctionDeclaration node) { throw unimplemented(node); }
    @Override public void visit (DeclarationList node) { throw unimplemented(node); }

    // TODO remove once we have implemented everything
    private RuntimeException unimplemented (Node node) {
        return new RuntimeException("implement visit (" + node.getClass().getSimpleName() + ")");
    }
}