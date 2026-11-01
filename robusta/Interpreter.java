package robusta;

import ast.*;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

class Interpreter implements NodeVisitor {

    private final InputStream in;
    private Object lastValue;
    private final Map<Symbol, Object> values = new HashMap<>();
    private boolean returned = false;
    private final java.util.Scanner input;

    public Interpreter(InputStream in) {
        this.in = in;
        this.input = new java.util.Scanner(in);
    }

    public void interpret(AST ast) {
        if (ast == null) {
            return;
        }
        ast.getComputation().accept(this);
    }

    private Object valueOf(Expression expr) {
        lastValue = null;
        expr.accept(this);
        return lastValue;
    }

    private Object defaultValue(types.Type type) {
        if (type instanceof types.IntType) {
            return 0;
        }
        if (type instanceof types.FloatType) {
            return 0.0f;
        }
        if (type instanceof types.BoolType) {
            return false;
        }
        if (type instanceof types.ArrayType arrayType) {
            Object[] arr = new Object[arrayType.size()];
            for (int i = 0; i < arr.length; i++) {
                arr[i] = defaultValue(arrayType.baseType());
            }
            return arr;
        }
        throw new RuntimeException("No default value for type: " + type);
    }

    private Object load(Expression lvalue) {
        if (lvalue instanceof AddressOf a) {
            return values.get(a.symbol());
        }
        if (lvalue instanceof ArrayIndex ai) {
            Object[] arr = (Object[]) load(ai.base());
            int i = (Integer) valueOf(ai.index());
            return arr[i];
        }
        throw new RuntimeException("Not an l-value: " + lvalue);
    }

    private void store(Expression lvalue, Object value) {
        if (lvalue instanceof AddressOf a) {
            values.put(a.symbol(), value);
            return;
        }
        if (lvalue instanceof ArrayIndex ai) {
            Object[] arr = (Object[]) load(ai.base());
            int i = (Integer) valueOf(ai.index());
            arr[i] = value;
            return;
        }
        throw new RuntimeException("Not an l-value: " + lvalue);
    }

    // Arithmetic on runtime values, used by compound assignment (+=, ++, ...).
    private Object apply(Token.Kind op, Object lhs, Object rhs) {
        if (lhs instanceof Integer l && rhs instanceof Integer r) {
            return switch (op) {
                case ADD -> l + r;
                case SUB -> l - r;
                case MUL -> l * r;
                case DIV -> l / r;
                case MOD -> l % r;
                case POW -> (int) Math.pow(l, r);
                default  -> throw new RuntimeException("Bad arithmetic op: " + op);
            };
        }
        float l = ((Number) lhs).floatValue();
        float r = ((Number) rhs).floatValue();
        return switch (op) {
            case ADD -> l + r;
            case SUB -> l - r;
            case MUL -> l * r;
            case DIV -> l / r;
            case MOD -> l % r;
            case POW -> (float) Math.pow(l, r);
            default  -> throw new RuntimeException("Bad arithmetic op: " + op);
        };
    }

    // literal
    @Override
    public void visit(BoolLiteral node) {
        lastValue = Boolean.parseBoolean(node.token().lexeme());
    }

    @Override
    public void visit(IntegerLiteral node) {
        lastValue = Integer.parseInt(node.token().lexeme());
    }

    @Override
    public void visit(FloatLiteral node) {
        lastValue = toHalfPrecision(Float.parseFloat(node.token().lexeme()));
    }

    // Number literals are 16-bit (DLX format), so float literals are rounded to IEEE half precision.
    private static float toHalfPrecision(float f) {
        if (f == 0.0f || Float.isNaN(f) || Float.isInfinite(f)) {
            return f;
        }
        if (Math.abs(f) < 0x1.0p-14f) { // subnormal in half precision
            return (float) (Math.rint(f * 0x1.0p24) * 0x1.0p-24);
        }
        // keep 10 of the 23 mantissa bits, rounding to nearest even
        int bits = Float.floatToIntBits(f);
        bits += 0xFFF + ((bits >> 13) & 1);
        bits &= 0xFFFFE000;
        return Float.intBitsToFloat(bits);
    }

    // designator
    @Override
    public void visit(AddressOf node) {
        lastValue = load(node);
    }

    @Override
    public void visit(ArrayIndex node) {
        lastValue = load(node);
    }

    @Override
    public void visit(Dereference node) {
        lastValue = load(node.expression());
    }

    // groupExpr
    @Override
    public void visit(LogicalNot node) {
        Object value = valueOf(node.expr());
        lastValue = !((Boolean) value);
    }
    
    // powExpr
    @Override
    public void visit(Power node) {
        Object lhs = valueOf(node.lhs());
        Object rhs = valueOf(node.rhs());

        if (lhs instanceof Integer) {
            lastValue = (int) Math.pow((Integer) lhs, (Integer) rhs);
        } else {
            lastValue = (float) Math.pow(((Number) lhs).floatValue(), ((Number) rhs).floatValue());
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

        lastValue = apply(Token.Kind.MOD, lhs, rhs);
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
                lastValue = lhs.equals(rhs);
                break;
            case NOT_EQUAL:
                lastValue = !lhs.equals(rhs);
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
        Expression target = node.lhs();
        Object result;

        switch (node.assignOp().kind()) {
            case ASSIGN     -> result = valueOf(node.rhs());
            case UNI_INC    -> result = apply(Token.Kind.ADD, load(target), 1);
            case UNI_DEC    -> result = apply(Token.Kind.SUB, load(target), 1);
            case ADD_ASSIGN -> result = apply(Token.Kind.ADD, load(target), valueOf(node.rhs()));
            case SUB_ASSIGN -> result = apply(Token.Kind.SUB, load(target), valueOf(node.rhs()));
            case MUL_ASSIGN -> result = apply(Token.Kind.MUL, load(target), valueOf(node.rhs()));
            case DIV_ASSIGN -> result = apply(Token.Kind.DIV, load(target), valueOf(node.rhs()));
            case MOD_ASSIGN -> result = apply(Token.Kind.MOD, load(target), valueOf(node.rhs()));
            case POW_ASSIGN -> result = apply(Token.Kind.POW, load(target), valueOf(node.rhs()));
            default -> throw new RuntimeException("Bad assign op: " + node.assignOp());
        }

        store(target, result);
    }

    // funcCall
    @Override
    public void visit(ArgumentList node) {
        for (Expression arg : node) {
            arg.accept(this);
        }
    }
    
    @Override
    public void visit(FunctionCall node) {
        List<Object> args = new ArrayList<>();
        for (Expression arg : node.arguments()) {
            args.add(valueOf(arg));
        }
        switch (node.function().lexeme()) {
            case "readInt"   -> { System.out.print("int? ");           lastValue = input.nextInt(); }
            case "readFloat" -> { System.out.print("float? ");         lastValue = input.nextFloat(); }
            case "readBool"  -> { System.out.print("true or false? "); lastValue = input.nextBoolean(); }
            case "printInt", "printBool" -> System.out.print(args.get(0) + " ");
            case "printFloat" -> System.out.print(String.format("%.2f ", (Float) args.get(0)));
            case "println"   -> System.out.println();
            case "arrcpy"    -> System.arraycopy((Object[]) args.get(1), 0, (Object[]) args.get(0), 0, (Integer) args.get(2));
            default -> throw new RuntimeException("Unknown function: " + node.function().lexeme());
        }
    }

    // ifStat
    @Override
    public void visit(IfStatement node) {
        Object condition = valueOf(node.expression());
        if ((Boolean) condition) {
            node.statementSequence().accept(this);
        } else if (node.elseStatementSequence() != null) {
            node.elseStatementSequence().accept(this);
        }
    }

    // whileStat
    @Override
    public void visit(WhileStatement node) {
        Object condition = valueOf(node.condition());
        while ((Boolean) condition) {
            node.body().accept(this);
            condition = valueOf(node.condition());
        }
    }

    // repeatStat
    @Override
    public void visit(RepeatStatement node) {
        Object condition = valueOf(node.condition());
        do {
            node.body().accept(this);
            condition = valueOf(node.condition());
        } while ((Boolean) condition);
    }

    // returnStat
    @Override
    public void visit(ReturnStatement node) {
        if (node.expression() != null) {
            lastValue = valueOf(node.expression());
        }
        returned = true;
    }

    // statSeq
    @Override
    public void visit(StatementSequence node) {
        for (Statement statement : node) {
            statement.accept(this);
            if (returned) {
                return;
            }
        }
    }

    // varDecl
    @Override
    public void visit(VariableDeclaration node) {
        values.put(node.symbol(), defaultValue(node.symbol().type()));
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
        for (Declaration declaration : node) {
            declaration.accept(this);
        }
    }

    @Override
    public void visit(Computation node) {
        node.variables().accept(this);
        node.functions().accept(this);
        node.mainStatementSequence().accept(this);
    }
}