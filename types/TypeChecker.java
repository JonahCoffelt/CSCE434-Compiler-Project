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
        if (result instanceof ErrorType errorType) {
            reportError(node.lineNumber(), node.charPosition(), errorType.message());
        }
        return result;
    }

    // Tests print ErrorType as ErrorType(message), not ErrorType.toString() ("error").
    private String formatType (Type type) {
        if (type == null) {
            return "null";
        }
        if (type instanceof ErrorType errorType) {
            return "ErrorType(" + errorType.message() + ")";
        }
        return type.toString();
    }

    private boolean typesMatch (Type expected, Type actual) {
        if (actual == null) {
            return false;
        }
        if (!expected.getClass().equals(actual.getClass())) {
            return false;
        }
        if (expected instanceof ArrayType expectedArray && actual instanceof ArrayType actualArray) {
            return expectedArray.equivalent(actualArray);
        }
        return true;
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
        errorBuffer.append("TypeError(");
        errorBuffer.append(lineNum);
        errorBuffer.append(",");
        errorBuffer.append(charPos);
        errorBuffer.append(")");
        errorBuffer.append("[");
        errorBuffer.append(message);
        errorBuffer.append("]\n");
    }

    public boolean hasError () {
        return errorBuffer.length() != 0;
    }

    public String errorReport () {
        return errorBuffer.toString();
    }

    @Override
    public void visit (Computation node) {
        currentFunction = node.main();
        node.variables().accept(this);
        node.functions().accept(this);
        node.mainStatementSequence().accept(this);
    }

    @Override public void visit (BoolLiteral node) {
        lastType = new BoolType();
    }

    @Override public void visit (IntegerLiteral node) {
        lastType = new IntType();
    }

    @Override public void visit (FloatLiteral node) {
        lastType = new FloatType();
    }

    @Override public void visit (AddressOf node) {
        lastType = node.symbol().type();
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
        lastType = checkResult(node, result);
    }

    @Override public void visit (ArgumentList node) {
        TypeList argTypes = new TypeList();
        for (Expression e : node) {
            argTypes.append(typeOf(e));
        }
        lastType = argTypes;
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
        Type cond = typeOf(node.condition());

        if (!(cond instanceof BoolType)) {
            reportError(
                node.lineNumber(),
                node.charPosition(),
                "WhileStat requires bool condition not " + formatType(cond) + "."
            );
        }

        node.body().accept(this);
    }

    @Override public void visit (RepeatStatement node) {
        Type cond = typeOf(node.condition());

        if (!(cond instanceof BoolType)) {
            reportError(
                node.lineNumber(),
                node.charPosition(),
                "RepeatStat requires bool condition not " + formatType(cond) + "."
            );
        }

        node.body().accept(this);
    }

    @Override public void visit (ReturnStatement node) {
        Type expected = ((FuncType) currentFunction.type()).returnType();
        Type result = typeOf(node.expression());

        if (!typesMatch(expected, result)) {
            reportError(
                node.lineNumber(),
                node.charPosition(),
                "ReturnStat requires " + formatType(expected) + " not " + formatType(result) + "."
            );
        }
    }

    @Override public void visit (StatementSequence node) {
        for (Statement statement : node) {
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
        
    }

    @Override public void visit (DeclarationList node) {
        for (Declaration declaration : node) {
            declaration.accept(this);
        }
    }
}