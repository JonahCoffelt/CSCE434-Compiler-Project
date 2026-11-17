package ir;

import ast.*;
import ir.cfg.*;
import ir.tac.*;
import ir.tac.Literal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import robusta.Symbol;
import types.Type;

// Walks the type-checked AST and builds the IR - one CFG per function plus main.
// Expressions leave their result in lastValue
// statements emit TAC into the current block.
public class IRGenerator implements NodeVisitor {

    private final CFGForest forest;
    private CFG currentCFG;          // function being generated
    private BasicBlock currentBlock; // block new instructions go into
    private Value lastValue;         // result of the last expression visited
    private Variable returnVar;      // value returned by the current function, null if void

    // symbol table
    private final Map<String, List<Symbol>> functions;

    public IRGenerator () {
        this.forest = new CFGForest();
        this.currentCFG = null;
        this.currentBlock = null;
        this.lastValue = null;
        this.functions = new HashMap<>();
    }

    // entry point
    public CFGForest generate (AST ast) {
        ast.getComputation().accept(this);
        for (CFG cfg : forest) {
            cfg.pruneUnreachable();
            cfg.computeDominators();
            cfg.computeDominanceFrontier();
            cfg.computeVariableDefs();
            cfg.convertToSSA();
            cfg.checkUninitializedVariables();
        }
        return forest;
    }

    // helpers ====================================================================

    // visit an expression and return the Value holding its result
    private Value valueOf (Expression expr) {
        lastValue = null;
        expr.accept(this);
        return lastValue;
    }

    // append an instruction to the current block
    private void emit (TAC tac) {
        currentBlock.addTAC(tac);
    }

    private int nextId () {
        return forest.nextInstrId();
    }

    private Variable newTemp (Type type) {
        return forest.newTemp(type);
    }

    // type stored at a designator
    private Type designatorType (Expression designator) {
        if (designator instanceof AddressOf a) {
            return a.symbol().type();
        }
        if (designator instanceof ArrayIndex i) {
            return ((types.ArrayType) designatorType(i.base())).baseType();
        }
        throw new IllegalArgumentException("not a designator: " + designator);
    }

    // emit code that jumps to target when cond is false and falls through when true.
    // the caller adds the CFG edges.
    private void branchIfFalse (Expression cond, BasicBlock target) {
        if (cond instanceof Relation rel) {
            // x < y  ->  t = cmp x y
            // bge t target
            Variable cmp = emitCmp(rel);
            emit(new Branch(nextId(), relationCond(rel).negate(), cmp, target));
        } else {
            // any other bool is 0/1: jump when it is 0 (false)
            Value value = valueOf(cond);
            emit(new Branch(nextId(), Branch.Cond.EQ, value, target));
        }
    }

    // t = cmp lhs rhs, giving -1/0/1
    private Variable emitCmp (Relation rel) {
        Value lhs = valueOf(rel.lhs());
        Value rhs = valueOf(rel.rhs());
        Variable cmp = newTemp(new types.IntType());
        emit(new Cmp(nextId(), cmp, lhs, rhs));
        return cmp;
    }

    // the branch condition that is true when the relation holds
    private Branch.Cond relationCond (Relation rel) {
        return switch (rel.operator().kind()) {
            case EQUAL_TO      -> Branch.Cond.EQ;
            case NOT_EQUAL     -> Branch.Cond.NE;
            case LESS_THAN     -> Branch.Cond.LT;
            case LESS_EQUAL    -> Branch.Cond.LE;
            case GREATER_THAN  -> Branch.Cond.GT;
            case GREATER_EQUAL -> Branch.Cond.GE;
            default -> throw new IllegalArgumentException("not a relation: " + rel.operator());
        };
    }

    // size in bytes
    private int sizeOf (Type type) {
        if (type instanceof types.ArrayType array) {
            if (array.size() == null) {
                throw new UnsupportedOperationException("size of an array parameter is unknown: " + type);
            }
            return array.size() * sizeOf(array.baseType());
        }
        return 4;
    }

    // an int constant operand
    private Literal intLiteral (int value) {
        return new Literal(new IntegerLiteral(0, 0, robusta.Token.INT_VAL(value, 0, 0)));
    }

    // #true or #false
    private Literal boolLiteral (boolean value) {
        return new Literal(new BoolLiteral(0, 0, new robusta.Token(String.valueOf(value), 0, 0)));
    }

    // 1 of the given type, for ++ and --
    private Literal oneOf (Type type) {
        if (type instanceof types.FloatType) {
            return new Literal(new FloatLiteral(0, 0, robusta.Token.FLOAT_VAL(1.0f, 0, 0)));
        }
        return intLiteral(1);
    }

    // DLX ARRCPY starts pointers at the last element
    private void emitArrcpy (Value dest, Value src, Value count, Value lastOffset) {
        Variable destLast = newTemp(new types.IntType());
        emit(new Adda(nextId(), destLast, dest, lastOffset));
        Variable srcLast = newTemp(new types.IntType());
        emit(new Adda(nextId(), srcLast, src, lastOffset));
        emit(new Arrcpy(nextId(), destLast, srcLast, count));
    }

    // the user-defined overload of name that takes argTypes, or null
    private Symbol resolveFunction (String name, types.TypeList argTypes) {
        for (Symbol sym : functions.getOrDefault(name, List.of())) {
            if (((types.FuncType) sym.type()).params().equivalent(argTypes)) {
                return sym;
            }
        }
        return null;
    }

    private BasicBlock newBlock () {
        return currentCFG.newBlock();
    }

    private void storeGlobals () {
        for (Symbol global : forest.globals()) {
            if (global.type() instanceof types.ArrayType) continue;
            emit(new Store(nextId(), new Variable(global), new GlobalAddress(global)));
        }
    }

    private void loadGlobals () {
        for (Symbol global : forest.globals()) {
            if (global.type() instanceof types.ArrayType) continue;
            emit(new Load(nextId(), new Variable(global), new GlobalAddress(global)));
        }
    }

    private void loadParams () {
        List<Symbol> params = currentCFG.params();
        for (int i = 0; i < params.size(); i++) {
            Symbol p = params.get(i);
            emit(new Load(nextId(), new Variable(p), new ParamAddress(p, i)));
        }
    }

    // literal ====================================================================

    @Override
    public void visit (BoolLiteral node) {
        lastValue = new Literal(node);
    }

    @Override
    public void visit (IntegerLiteral node) {
        lastValue = new Literal(node);
    }

    @Override
    public void visit (FloatLiteral node) {
        lastValue = new Literal(node);
    }

    // designator =================================================================

    @Override
    public void visit (AddressOf node) {
        Symbol sym = node.symbol();

        // array params hold a pointer so they stay variables
        if (sym.type() instanceof types.ArrayType && !currentCFG.params().contains(sym)) {
            lastValue = forest.globals().contains(sym) ? new GlobalAddress(sym) : new LocalAddress(sym);
            return;
        }
        
        lastValue = new Variable(sym);
    }

    @Override
    public void visit (ArrayIndex node) {
        // base is an address
        Value base = valueOf(node.base());
        Value index = valueOf(node.index());

        // for a multi-dim array the element is a whole sub-array
        Type elementType = designatorType(node);
        int stride = sizeOf(elementType);

        Variable offset = newTemp(new types.IntType());
        emit(new Mul(nextId(), offset, index, intLiteral(stride)));

        Type addressType = elementType instanceof types.ArrayType ? elementType : new types.IntType();
        Variable address = newTemp(addressType);
        emit(new Adda(nextId(), address, base, offset));
        lastValue = address;
    }

    @Override
    public void visit (Dereference node) {
        Expression target = node.expression();
        Value location = valueOf(target);

        if (target instanceof ArrayIndex && !(designatorType(target) instanceof types.ArrayType)) {
            Variable loaded = newTemp(designatorType(target));
            emit(new Load(nextId(), loaded, location));
            lastValue = loaded;

        // scalar or whole array
        } else {
            lastValue = location;
        }
    }

    // groupExpr ==================================================================

    @Override
    public void visit (LogicalNot node) {
        Value operand = valueOf(node.expr());
        Variable dest = newTemp(new types.BoolType());
        emit(new Not(nextId(), dest, operand));
        lastValue = dest;
    }

    // powExpr ====================================================================

    @Override
    public void visit (Power node) {
        Value lhs = valueOf(node.lhs());
        Value rhs = valueOf(node.rhs());
        Variable dest = newTemp(lhs.type());
        emit(new Pow(nextId(), dest, lhs, rhs));
        lastValue = dest;
    }

    // multExpr ===================================================================

    @Override
    public void visit (Multiplication node) {
        Value lhs = valueOf(node.lhs());
        Value rhs = valueOf(node.rhs());
        Variable dest = newTemp(lhs.type());
        emit(new Mul(nextId(), dest, lhs, rhs));
        lastValue = dest;
    }

    @Override
    public void visit (Division node) {
        Value lhs = valueOf(node.lhs());
        Value rhs = valueOf(node.rhs());
        Variable dest = newTemp(lhs.type());
        emit(new Div(nextId(), dest, lhs, rhs));
        lastValue = dest;
    }

    @Override
    public void visit (Modulo node) {
        Value lhs = valueOf(node.lhs());
        Value rhs = valueOf(node.rhs());
        Variable dest = newTemp(lhs.type());
        emit(new Mod(nextId(), dest, lhs, rhs));
        lastValue = dest;
    }

    @Override
    public void visit (LogicalAnd node) {
        Value lhs = valueOf(node.lhs());
        Value rhs = valueOf(node.rhs());
        Variable dest = newTemp(new types.BoolType());
        emit(new And(nextId(), dest, lhs, rhs));
        lastValue = dest;
    }

    // addExpr ====================================================================

    @Override
    public void visit (Addition node) {
        Value lhs = valueOf(node.lhs());
        Value rhs = valueOf(node.rhs());
        Variable dest = newTemp(lhs.type());
        emit(new Add(nextId(), dest, lhs, rhs));
        lastValue = dest;
    }

    @Override
    public void visit (Subtraction node) {
        Value lhs = valueOf(node.lhs());
        Value rhs = valueOf(node.rhs());
        Variable dest = newTemp(lhs.type());
        emit(new Sub(nextId(), dest, lhs, rhs));
        lastValue = dest;
    }

    @Override
    public void visit (LogicalOr node) {
        Value lhs = valueOf(node.lhs());
        Value rhs = valueOf(node.rhs());
        Variable dest = newTemp(new types.BoolType());
        emit(new Or(nextId(), dest, lhs, rhs));
        lastValue = dest;
    }

    // relExpr ====================================================================

    @Override
    public void visit (Relation node) {
        Variable cmp = emitCmp(node);
        Variable result = newTemp(new types.BoolType());

        BasicBlock falseBlock = newBlock();
        BasicBlock joinBlock = newBlock();

        emit(new Move(nextId(), result, boolLiteral(true)));
        emit(new Branch(nextId(), relationCond(node), cmp, joinBlock));
        currentBlock.addSuccessor(falseBlock);
        currentBlock.addSuccessor(joinBlock);

        currentBlock = falseBlock;
        emit(new Move(nextId(), result, boolLiteral(false)));
        currentBlock.addSuccessor(joinBlock);

        currentBlock = joinBlock;
        lastValue = result;
    }

    // assign =====================================================================

    @Override
    public void visit (Assignment node) {
        Expression target = node.lhs();
        boolean isElement = target instanceof ArrayIndex;

        Type type = designatorType(target);
        robusta.Token.Kind op = node.assignOp().kind();

        // unary has no rhs
        Value rhs = node.rhs() == null ? oneOf(type) : valueOf(node.rhs());
        Value dest = valueOf(target);

        // whole-array assignment
        if (type instanceof types.ArrayType array) {
            // an array parameter has no size, so use the other side's
            Type sized = array.size() != null ? array : rhs.type();
            int words = sizeOf(sized) / 4;
            emitArrcpy(dest, rhs, intLiteral(words), intLiteral(4 * (words - 1)));
            return;
        }

        // compound ops need the current value
        // an array element has to be loaded first
        Value current = dest;
        if (isElement && op != robusta.Token.Kind.ASSIGN) {
            Variable loaded = newTemp(type);
            emit(new Load(nextId(), loaded, dest));
            current = loaded;
        }

        Value result = rhs;
        if (op != robusta.Token.Kind.ASSIGN) {
            Variable combined = newTemp(type);
            emit(switch (op) {
                case ADD_ASSIGN, UNI_INC -> new Add(nextId(), combined, current, rhs);
                case SUB_ASSIGN, UNI_DEC -> new Sub(nextId(), combined, current, rhs);
                case MUL_ASSIGN -> new Mul(nextId(), combined, current, rhs);
                case DIV_ASSIGN -> new Div(nextId(), combined, current, rhs);
                case MOD_ASSIGN -> new Mod(nextId(), combined, current, rhs);
                case POW_ASSIGN -> new Pow(nextId(), combined, current, rhs);
                default -> throw new IllegalArgumentException("not an assignment op: " + op);
            });
            result = combined;
        }

        if (isElement) {
            emit(new Store(nextId(), result, dest)); // store value address
        } else {
            emit(new Move(nextId(), (Variable) dest, result));
        }
    }

    // funcCall ===================================================================

    @Override
    public void visit (ArgumentList node) {
        // noop, FunctionCall visits each argument itself
    }

    @Override
    public void visit (FunctionCall node) {
        String name = node.function().lexeme();

        // evaluate the arguments left to right
        List<Value> argValues = new ArrayList<>();
        types.TypeList argTypes = new types.TypeList();
        for (Expression arg : node.arguments()) {
            Value value = valueOf(arg);
            argValues.add(value);
            argTypes.append(value.type());
        }
        lastValue = null; // void calls leave no value

        // user-defined function
        Symbol function = resolveFunction(name, argTypes);
        if (function != null) {
            ValueList args = new ValueList();
            for (Value value : argValues) {
                args.add(value);
            }
            Type returnType = ((types.FuncType) function.type()).returnType();
            Variable dest = returnType instanceof types.VoidType ? null : newTemp(returnType);

            storeGlobals();
            emit(new Call(nextId(), dest, function, args));
            lastValue = dest;
            loadGlobals();

            return;
        }

        // built-ins get their own TAC
        switch (name) {
            case "readInt" -> {
                Variable dest = newTemp(new types.IntType());
                emit(new Read(nextId(), dest));
                lastValue = dest;
            }
            case "readFloat" -> {
                Variable dest = newTemp(new types.FloatType());
                emit(new ReadF(nextId(), dest));
                lastValue = dest;
            }
            case "readBool" -> {
                Variable dest = newTemp(new types.BoolType());
                emit(new ReadB(nextId(), dest));
                lastValue = dest;
            }
            case "printInt"   -> emit(new Write(nextId(), argValues.get(0)));
            case "printFloat" -> emit(new WriteF(nextId(), argValues.get(0)));
            case "printBool"  -> emit(new WriteB(nextId(), argValues.get(0)));
            case "println"    -> emit(new WriteNL(nextId()));
            case "arrcpy"     -> {
                Value count = argValues.get(2);
                Variable bytes = newTemp(new types.IntType());
                emit(new Mul(nextId(), bytes, count, intLiteral(4)));
                Variable lastOffset = newTemp(new types.IntType());
                emit(new Sub(nextId(), lastOffset, bytes, intLiteral(4)));
                emitArrcpy(argValues.get(0), argValues.get(1), count, lastOffset);
            }
            default -> throw new IllegalStateException("no function " + name + "(" + argTypes + ")");
        }
    }

    // ifStat =====================================================================

    @Override
    public void visit (IfStatement node) {
        boolean hasElse = node.elseStatementSequence() != null;

        BasicBlock thenBlock = newBlock();
        BasicBlock elseBlock = hasElse ? newBlock() : null;
        BasicBlock joinBlock = newBlock();
        BasicBlock falseTarget = hasElse ? elseBlock : joinBlock;

        // condition
        branchIfFalse(node.expression(), falseTarget);
        currentBlock.addSuccessor(thenBlock);
        currentBlock.addSuccessor(falseTarget);

        // then block
        currentBlock = thenBlock;
        node.statementSequence().accept(this);
        if (hasElse) {
            emit(new Bra(nextId(), joinBlock)); // skip over the else block
        }
        currentBlock.addSuccessor(joinBlock);

        // else block
        if (hasElse) {
            currentBlock = elseBlock;
            node.elseStatementSequence().accept(this);
            currentBlock.addSuccessor(joinBlock);
        }

        currentBlock = joinBlock;
    }

    // whileStat ==================================================================

    @Override
    public void visit (WhileStatement node) {
        BasicBlock header = newBlock();
        BasicBlock body = newBlock();
        BasicBlock exit = newBlock();

        // header
        currentBlock.addSuccessor(header);
        currentBlock = header;
        branchIfFalse(node.condition(), exit);
        currentBlock.addSuccessor(body);
        currentBlock.addSuccessor(exit);

        // body
        currentBlock = body;
        node.body().accept(this);
        
        // jump back to header
        emit(new Bra(nextId(), header));
        currentBlock.addSuccessor(header);

        // exit
        currentBlock = exit;
    }

    // repeatStat =================================================================

    @Override
    public void visit (RepeatStatement node) {
        BasicBlock body = newBlock();
        BasicBlock exit = newBlock();

        // it always runs at least once
        currentBlock.addSuccessor(body);
        currentBlock = body;
        node.body().accept(this);

        // until cond
        branchIfFalse(node.condition(), body);
        currentBlock.addSuccessor(body); // branch back
        currentBlock.addSuccessor(exit); // fall-through

        currentBlock = exit;
    }

    // returnStat =================================================================

    @Override
    public void visit (ReturnStatement node) {
        BasicBlock exit = currentCFG.exit();

        // optional return value
        if (node.expression() != null) {
            Value value = valueOf(node.expression());
            emit(new Move(nextId(), returnVar, value));
        }

        // jump to the single epilogue
        emit(new Bra(nextId(), exit));
        currentBlock.addSuccessor(exit);

        // code after a return is unreachable so give it empty block
        currentBlock = newBlock();
    }

    // statSeq ====================================================================

    @Override
    public void visit (StatementSequence node) {
        for (Statement stmt : node) {
            stmt.accept(this);
        }
    }

    // varDecl ====================================================================

    @Override
    public void visit (VariableDeclaration node) {
        // noop
    }

    // funcBody ===================================================================

    @Override
    public void visit (FunctionBody node) {
        for (Declaration decl : node.declarations()) {
            decl.accept(this);
        }
        for (Statement stmt : node.statements()) {
            stmt.accept(this);
        }
    }

    // funcDecl ===================================================================

    @Override
    public void visit (FunctionDeclaration node) {
        currentCFG = forest.newFunction(node.symbol(), node.params());
        currentBlock = currentCFG.entry();
        loadParams();
        loadGlobals();

        // create exit block
        BasicBlock exit = currentCFG.newBlock();
        currentCFG.setExit(exit);

        // set up return value
        Type returnType = ((types.FuncType) node.symbol().type()).returnType();
        returnVar = returnType instanceof types.VoidType ? null : newTemp(returnType);

        node.body().accept(this);

        // go to exit after body
        currentBlock.addSuccessor(exit);
        currentBlock = exit;

        storeGlobals();
        emit(new Return(nextId(), returnVar));
    }

    // computation ================================================================

    @Override
    public void visit (DeclarationList node) {
        for (Declaration decl : node) {
            decl.accept(this);
        }
    }

    @Override
    public void visit (Computation node) {
        // record globals
        for (Declaration decl : node.variables()) {
            forest.addGlobal(decl.symbol());
        }

        // record every function first
        for (Declaration decl : node.functions()) {
            functions.computeIfAbsent(decl.symbol().name(), k -> new ArrayList<>()).add(decl.symbol());
        }

        // one CFG per function
        node.functions().accept(this);

        // main
        currentCFG = forest.newMain(node.main());
        currentBlock = currentCFG.entry();

        // zero globals
        loadGlobals();

        BasicBlock exit = currentCFG.newBlock();
        currentCFG.setExit(exit);

        // "return;" in main just jumps to exit
        returnVar = null; 

        node.mainStatementSequence().accept(this);

        currentBlock.addSuccessor(exit);
        currentBlock = exit;
        emit(new End(nextId()));
    }
}
