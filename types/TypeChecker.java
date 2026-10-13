package types;

import ast.*;
import robusta.Symbol;

public class TypeChecker implements NodeVisitor {

    private StringBuilder errorBuffer;
    private Symbol currentFunction;
    private Type lastType;

    private Type typeOf (Expression expr) {
        lastType = null;
        expr.accept(this);
        return lastType;
    }

    // Reports result if it is an ErrorType, then returns it unchanged.
    private Type checkResult (Node node, Type result) {
        if (result instanceof ErrorType) {
            reportError(node.lineNumber(), node.charPosition(), ((ErrorType) result).message());
        }
        return result;
    }

    // Tests print ErrorType as ErrorType(message), not ErrorType.toString() ("error").
    private String formatType (Type type) {
        if (type instanceof ErrorType) {
            return "ErrorType(" + ((ErrorType) type).message() + ")";
        }
        return type.toString();
    }

    // Type the condition and require bool. statName is IfStat / WhileStat / RepeatStat.
    // Child errors stay on the condition; this only reports the statement error.
    private void requireBoolCondition (Node node, Expression condition, String statName) {
        Type cond = typeOf(condition);
        if (!(cond instanceof BoolType)) {
            reportError(
                node.lineNumber(),
                node.charPosition(),
                statName + " requires bool condition not " + formatType(cond) + "."
            );
        }
    }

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

    @Override public void visit (BoolLiteral node) {  
        // pass
    }

    @Override public void visit (IntegerLiteral node) {
        // pass
    }

    @Override public void visit (FloatLiteral node) {
        // pass
    }

    @Override public void visit (AddressOf node) {
        // pass
    }

    @Override public void visit (ArrayIndex node) { 
        Type base = typeOf(node.base());
        Type index = typeOf(node.index());
        Type result = base.index(index);
        lastType = checkResult(node, result);
    }

    @Override public void visit (Dereference node) {
        Type operand = typeOf(node.expression());
        Type result = operand.deref();
        lastType = checkResult(node, result);
    }

    @Override public void visit (LogicalNot node) {
        Type operand = typeOf(node.expr());
        Type result = operand.not();
        lastType = checkResult(node, result);
    }

    @Override public void visit (Power node) {
        Type lhs = typeOf(node.lhs());
        Type rhs = typeOf(node.rhs());
        Type result = lhs.pow(rhs);
        lastType = checkResult(node, result);
    }

    @Override public void visit (Multiplication node) {
        Type lhs = typeOf(node.lhs());
        Type rhs = typeOf(node.rhs());
        Type result = lhs.mul(rhs);
        lastType = checkResult(node, result);
    }

    @Override public void visit (Division node) {
        Type lhs = typeOf(node.lhs());
        Type rhs = typeOf(node.rhs());
        Type result = lhs.div(rhs);
        lastType = checkResult(node, result);
    }

    @Override public void visit (Modulo node) {
        Type lhs = typeOf(node.lhs());
        Type rhs = typeOf(node.rhs());
        Type result = lhs.mod(rhs);
        lastType = checkResult(node, result);
    }
    
    @Override public void visit (LogicalAnd node) {
        Type lhs = typeOf(node.lhs());
        Type rhs = typeOf(node.rhs());
        Type result = lhs.and(rhs);
        lastType = checkResult(node, result);
    }

    @Override public void visit (Addition node) {
        Type lhs = typeOf(node.lhs());
        Type rhs = typeOf(node.rhs());
        Type result = lhs.add(rhs);
        lastType = checkResult(node, result);
    }

    @Override public void visit (Subtraction node) {
        Type lhs = typeOf(node.lhs());
        Type rhs = typeOf(node.rhs());
        Type result = lhs.sub(rhs);
        lastType = checkResult(node, result);
    }

    @Override public void visit (LogicalOr node) {
        Type lhs = typeOf(node.lhs());
        Type rhs = typeOf(node.rhs());
        Type result = lhs.or(rhs);
        lastType = checkResult(node, result);
    }

    @Override public void visit (Relation node) {
        Type lhs = typeOf(node.lhs());
        Type rhs = typeOf(node.rhs());
        Type result = lhs.compare(rhs);
        lastType = checkResult(node, result);
    }

    @Override public void visit (Assignment node) {
        Type lhs = typeOf(node.lhs());
        Type rhs = typeOf(node.rhs());
        Type result = lhs.assign(rhs);
    }

    @Override public void visit (ArgumentList node) {

    }

    @Override public void visit (FunctionCall node) {

    }

    @Override public void visit (IfStatement node) {
        Type cond = typeOf(node.expression());

        if (!(cond instanceof BoolType)) {
            reportError(
                node.lineNumber(),
                node.charPosition(),
                "IfStat requires bool condition not " + formatType(cond) + "."
            );
        }

        node.statementSequence().accept(this);
        if (node.elseStatementSequence() != null) {
            node.elseStatementSequence().accept(this);
        }
    }

    @Override public void visit (WhileStatement node) {
        Type cond = typeOf(node.expression());

        if (!(cond instanceof BoolType)) {
            reportError(
                node.lineNumber(),
                node.charPosition(),
                "WhileStat requires bool condition not " + formatType(cond) + "."
            );
        }

        node.statementSequence().accept(this);
        if (node.elseStatementSequence() != null) {
            node.elseStatementSequence().accept(this);
        }
    }

    @Override public void visit (RepeatStatement node) {
        Type cond = typeOf(node.expression());

        if (!(cond instanceof BoolType)) {
            reportError(
                node.lineNumber(),
                node.charPosition(),
                "RepeatStat requires bool condition not " + formatType(cond) + "."
            );
        }

        node.statementSequence().accept(this);
    }

    @Override public void visit (ReturnStatement node) {
        Type returnType = currentFunction.type();
        Type result = typeOf(node.expression());

        if (!(result instanceof returnType)) {
            reportError(
                node.lineNumber(),
                node.charPosition(),
                "ReturnStat requires " + returnType.toString() + " not " + formatType(result) + "."
            );
        }
    }

    @Override public void visit (StatementSequence node) {
        for (Statement statement : node.statements()) {
            statement.accept(this);
        }
    }

    @Override public void visit (VariableDeclaration node) {
        // pass
    }

    @Override public void visit (FunctionBody node) {
        node.declarations().accept(this);
        node.statements().accept(this);
    }

    @Override public void visit (FunctionDeclaration node) {
        currentFunction = node.symbol();
        node.functionBody().accept(this);
    }

    @Override public void visit (DeclarationList node) {
        for (Declaration declaration : node.declarations()) {
            declaration.accept(this);
        }
    }
}