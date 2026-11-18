package types;

import ast.*;
import java.util.ArrayList;
import robusta.Symbol;
import robusta.SymbolTable;

public class TypeChecker implements NodeVisitor {

    private StringBuilder errorBuffer;
    private Symbol currentFunction;
    private final SymbolTable symbolTable;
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

    private String formatType (Type type) {
        if (type == null) {
            return "null";
        }
        if (type instanceof TypeList typeList) {
            StringBuilder sb = new StringBuilder("TypeList(");
            boolean first = true;
            for (Type element : typeList) {
                if (!first) {
                    sb.append(',');
                }
                sb.append(formatType(element));
                first = false;
            }
            sb.append(')');
            return sb.toString();
        }
        return type.toString();
    }

    private Integer constantIntValue (Expression expr) {
        if (expr instanceof IntegerLiteral literal) {
            return Integer.valueOf(literal.token().lexeme());
        }
        if (expr instanceof Subtraction sub) {
            Integer left = constantIntValue(sub.lhs());
            Integer right = constantIntValue(sub.rhs());
            if (left != null && right != null) {
                return left - right;
            }
        }
        return null;
    }

    private boolean isNegativeLiteral (Expression expr) {
        return expr instanceof IntegerLiteral literal && Integer.parseInt(literal.token().lexeme()) < 0;
    }

    private String arrayRootName (Expression expr) {
        if (expr instanceof AddressOf addressOf) {
            return addressOf.symbol().name();
        }
        if (expr instanceof ArrayIndex arrayIndex) {
            return arrayRootName(arrayIndex.base());
        }
        return "";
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
        symbolTable = new SymbolTable();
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

        // register all functions before reading their calls
        for (Declaration decl : node.functions()) {
            symbolTable.insert(decl.symbol().token(), decl.symbol().type());
        }

        node.functions().accept(this);
        currentFunction = node.main();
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
        if (!(result instanceof ErrorType) && base instanceof ArrayType arrayType) {
            Integer size = arrayType.size();
            Integer idx = constantIntValue(node.index());
            if (size != null && idx != null && (idx < 0 || idx >= size)) {
                String message = "Array Index Out of Bounds : " + idx + " for array " + arrayRootName(node.base());
                result = new ErrorType(message);
                reportError(node.lineNumber(), node.charPosition(), message);
                lastType = result;
                return;
            }
        }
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
        if (isNegativeLiteral(node.lhs()) || isNegativeLiteral(node.rhs())) {
            result = new ErrorType("Cannot raise to a negative literal base or exponent.");
        }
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
        if (node.rhs() instanceof IntegerLiteral literal && Integer.parseInt(literal.token().lexeme()) == 0) {
            result = new ErrorType("Cannot divide by zero.");
        }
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
        robusta.Token.Kind op = node.operator().kind();
        Type result;
        // bools only support equality
        if (lhs instanceof BoolType && (op == robusta.Token.Kind.EQUAL_TO || op == robusta.Token.Kind.NOT_EQUAL)) {
            result = rhs instanceof BoolType ? new BoolType() : new ErrorType("Cannot compare bool with " + rhs + ".");
        } else {
            result = lhs.compare(rhs);
        }
        lastType = checkResult(node, result);
    }

    @Override public void visit (Assignment node) {
        Type lhs = typeOf(node.lhs());
        if (node.rhs() == null) {
            lastType = checkResult(node, lhs.assign(lhs));
            return;
        }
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
        node.arguments().accept(this);
        TypeList argTypes = (TypeList) lastType;

        ArrayList<FuncType> matches = new ArrayList<>();
        for (Symbol sym : symbolTable.lookupAll(node.function().lexeme())) { // matching names
            if (sym.type() instanceof FuncType funcType && funcType.params().equivalent(argTypes)) { // matching arguments
                matches.add(funcType);
            }
        }

        if (matches.size() == 1) {
            lastType = matches.get(0).returnType();
            return;
        }
        String problem = matches.isEmpty() ? "matches no function signature." : "matches multiple function signatures.";
        lastType = checkResult(node, new ErrorType("Call with args " + formatType(argTypes) + " " + problem));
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
        node.body().accept(this);

        Type cond = typeOf(node.condition());

        if (!(cond instanceof BoolType)) {
            reportError(
                node.lineNumber(),
                node.charPosition(),
                "RepeatStat requires bool condition not " + formatType(cond) + "."
            );
        }
    }

    @Override public void visit (ReturnStatement node) {
        Type expected = ((FuncType) currentFunction.type()).returnType();

        // check for void return
        if (node.expression() == null) {
            if (!(expected instanceof VoidType)) {
                reportError(
                    node.lineNumber(),
                    node.charPosition(),
                    "Function " + currentFunction.name() + " returns void instead of " + formatType(expected) + "."
                );
            }
            return;
        }

        // check for type mismatch
        Type result = typeOf(node.expression());

        if (!typesMatch(expected, result)) {
            reportError(
                node.lineNumber(),
                node.charPosition(),
                "Function " + currentFunction.name() + " returns " + formatType(result) + " instead of " + formatType(expected) + "."
            );
        }
    }

    @Override public void visit (StatementSequence node) {
        for (Statement statement : node) {
            statement.accept(this);
        }
    }

    @Override public void visit (VariableDeclaration node) {
        checkArraySizes(node, node.symbol().type());
        symbolTable.insert(node.symbol().token(), node.symbol().type());
    }

    // recursively check for valid array sizes
    private void checkArraySizes (VariableDeclaration node, Type type) {
        if (type instanceof ArrayType arrayType) {
            Integer size = arrayType.size();
            if (size != null && size < 1) {
                reportError(
                    node.lineNumber(),
                    node.charPosition(),
                    "Array " + node.symbol().name() + " has invalid size " + size + "."
                );
            }
            checkArraySizes(node, arrayType.baseType());
        }
    }

    @Override public void visit (FunctionBody node) {
        node.declarations().accept(this);
        node.statements().accept(this);
    }

    @Override public void visit (FunctionDeclaration node) {
        symbolTable.enter();
        currentFunction = node.symbol();
        node.body().accept(this);
        symbolTable.exit();
    }

    @Override public void visit (DeclarationList node) {
        for (Declaration declaration : node) {
            declaration.accept(this);
        }
    }
}