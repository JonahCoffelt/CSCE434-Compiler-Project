package robusta;

import java.io.InputStream;
import ast.*;

class Interpreter implements NodeVisitor {

    private InputStream in;
    private SymbolTable symbolTable;
    private Object lastValue;

    public Interpreter(InputStream in, SymbolTable symbolTable) {
        this.in = in;
        this.symbolTable = symbolTable;
    }

    private Object valueOf(Expression expr) {
        lastValue = null;
        expr.accept(this);
        return lastValue;
    }

    // literal
    @Override
    public void visit(BoolLiteral node) {
        lastValue = node.value();
    }

    @Override
    public void visit(IntegerLiteral node) {
        lastValue = node.value();
    }

    @Override
    public void visit(FloatLiteral node) {
        lastValue = node.value();
    }

    // designator
    @Override
    public void visit(AddressOf node) {
        
    }

    @Override
    public void visit(ArrayIndex node) {

    }

    @Override
    public void visit(Dereference node) {

    }

    // groupExpr
    @Override
    public void visit(LogicalNot node) {

    }
    
    // powExpr
    @Override
    public void visit(Power node) {
        Object lhs = valueOf(node.lhs());
        Object rhs = valueOf(node.rhs());

        if (lhs instanceof Integer) {
            lastValue = (Integer) lhs ^ (Integer) rhs;
        } else {
            lastValue = ((Number) lhs).floatValue() ^ ((Number) rhs).floatValue();
        }
    }

    // multExpr
    @Override
    public void visit(Multiplication node) {
        Object lhs = valueOf(node.lhs());
        Object rhs = valueOf(node.rhs());

        if (lhs instanceof Integer) {
            lastValue = (Integer) lhs * (Integer) rhs;
        } else {
            lastValue = ((Number) lhs).floatValue() * ((Number) rhs).floatValue();
        }
    }
    
    @Override
    public void visit(Division node) {
        Object lhs = valueOf(node.lhs());
        Object rhs = valueOf(node.rhs());

        if (lhs instanceof Integer) {
            lastValue = (Integer) lhs / (Integer) rhs;
        } else {
            lastValue = ((Number) lhs).floatValue() / ((Number) rhs).floatValue();
        }
    }

    @Override
    public void visit(Modulo node) {
        Object lhs = valueOf(node.lhs());
        Object rhs = valueOf(node.rhs());

        lastValue = (Integer) lhs % (Integer) rhs;
    }
    
    @Override
    public void visit(LogicalAnd node) {
        Object lhs = valueOf(node.lhs());
        Object rhs = valueOf(node.rhs());

        lastValue = (Boolean) lhs && (Boolean) rhs;
    }

    // addExpr
    @Override
    public void visit(Addition node) {
        Object lhs = valueOf(node.lhs());
        Object rhs = valueOf(node.rhs());

        if (lhs instanceof Integer) {
            lastValue = (Integer) lhs + (Integer) rhs;
        } else {
            lastValue = ((Number) lhs).floatValue() + ((Number) rhs).floatValue();
        }
    }

    @Override
    public void visit(Subtraction node) {
        Object lhs = valueOf(node.lhs());
        Object rhs = valueOf(node.rhs());

        if (lhs instanceof Integer) {
            lastValue = (Integer) lhs - (Integer) rhs;
        } else {
            lastValue = ((Number) lhs).floatValue() - ((Number) rhs).floatValue();
        }
    }

    @Override
    public void visit(LogicalOr node) {
        Object lhs = valueOf(node.lhs());
        Object rhs = valueOf(node.rhs());

        lastValue = (Boolean) lhs || (Boolean) rhs;
    }
    
    // relExpr
    @Override
    public void visit(Relation node) {
        Object lhs = valueOf(node.lhs());
        Object rhs = valueOf(node.rhs());

        switch (node.operator().kind()) {
            case EQUAL_TO:
                lastValue = (Boolean) lhs == (Boolean) rhs;
                break;
            case NOT_EQUAL:
                lastValue = (Boolean) lhs != (Boolean) rhs;
                break;
            case LESS_THAN:
                if (lhs instanceof Integer) {
                    lastValue = (Integer) lhs < (Integer) rhs;
                } else {
                    lastValue = ((Number) lhs).floatValue() < ((Number) rhs).floatValue();
                }
                break;
            case GREATER_THAN:
                if (lhs instanceof Integer) {
                    lastValue = (Integer) lhs > (Integer) rhs;
                } else {
                    lastValue = ((Number) lhs).floatValue() > ((Number) rhs).floatValue();
                }
                break;
            case LESS_EQUAL:
                if (lhs instanceof Integer) {
                    lastValue = (Integer) lhs <= (Integer) rhs;
                } else {
                    lastValue = ((Number) lhs).floatValue() <= ((Number) rhs).floatValue();
                }
                break;
            case GREATER_EQUAL:
                if (lhs instanceof Integer) {
                    lastValue = (Integer) lhs >= (Integer) rhs;
                } else {
                    lastValue = ((Number) lhs).floatValue() >= ((Number) rhs).floatValue();
                }
                break;
        }
    }
    
    // assign
    @Override
    public void visit(Assignment node) {

    }

    // funcCall
    @Override
    public void visit(ArgumentList node) {

    }
    
    @Override
    public void visit(FunctionCall node) {

    }

    // ifStat
    @Override
    public void visit(IfStatement node) {

    }

    // whileStat
    @Override
    public void visit(WhileStatement node) {
        // pass
    }

    // repeatStat
    @Override
    public void visit(RepeatStatement node) {
        // pass
    }

    // returnStat
    @Override
    public void visit(ReturnStatement node) {

    }

    // statSeq
    @Override
    public void visit(StatementSequence node) {

    }

    // varDecl
    @Override
    public void visit(VariableDeclaration node) {

    }

    // funcBody
    @Override
    public void visit(FunctionBody node) {
        // pass
    }

    // funcDecl
    @Override
    public void visit(FunctionDeclaration node) {
        // pass
    }

    // computation
    @Override
    public void visit(DeclarationList node) {

    }

    @Override
    public void visit(Computation node) {

    }
}