package ir;

import ast.*;
import ir.cfg.*;
import ir.tac.*;
import ir.tac.Literal; // ast and ir.tac both have Literal; this picks the TAC one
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

    public IRGenerator () {
        this.forest = new CFGForest();
        this.currentCFG = null;
        this.currentBlock = null;
        this.lastValue = null;
    }

    // entry point
    public CFGForest generate (AST ast) {
        ast.getComputation().accept(this);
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

    // type stored at a designator: the variable's type, or the element type for a[i]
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
            Value lhs = valueOf(rel.lhs());
            Value rhs = valueOf(rel.rhs());
            Variable cmp = newTemp(new types.IntType());
            emit(new Cmp(nextId(), cmp, lhs, rhs));
            emit(new Branch(nextId(), relationCond(rel).negate(), cmp, target));
        } else {
            // any other bool is 0/1: jump when it is 0 (false)
            Value value = valueOf(cond);
            emit(new Branch(nextId(), Branch.Cond.EQ, value, target));
        }
    }

    // the branch condition that is true when the relation holds (applied to cmp's -1/0/1)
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

    // size in bytes: 4 per int/float/bool, arrays are size * element size
    private int sizeOf (Type type) {
        if (type instanceof types.ArrayType array) {
            if (array.size() == null) {
                throw new UnsupportedOperationException("size of an array parameter is unknown: " + type);
            }
            return array.size() * sizeOf(array.baseType());
        }
        return 4;
    }

    // an int constant operand, e.g. #4 for an element size or #1 for ++
    private Literal intLiteral (int value) {
        return new Literal(new IntegerLiteral(0, 0, robusta.Token.INT_VAL(value, 0, 0)));
    }

    private BasicBlock newBlock () {
        return currentCFG.newBlock();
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
        lastValue = new Variable(node.symbol());
    }

    @Override
    public void visit (ArrayIndex node) {
        // base is an address
        Value base = valueOf(node.base());
        Value index = valueOf(node.index());

        // for a multi-dim array the element is a whole sub-array
        int stride = sizeOf(designatorType(node));

        Variable offset = newTemp(new types.IntType());
        emit(new Mul(nextId(), offset, index, intLiteral(stride)));

        Variable address = newTemp(new types.IntType());
        emit(new Adda(nextId(), address, base, offset));
        lastValue = address;
    }

    @Override
    public void visit (Dereference node) {
        // TODO scalar: the variable itself; array element: load from the address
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
        // TODO cmp, then convert to a 0/1 bool when used as a value
    }

    // assign =====================================================================

    @Override
    public void visit (Assignment node) {
        Expression target = node.lhs();
        boolean isElement = target instanceof ArrayIndex;

        Value rhs = node.rhs() == null ? null : valueOf(node.rhs()); // unary
        Value dest = valueOf(target);

        Type type = designatorType(target);
        robusta.Token.Kind op = node.assignOp().kind();

        // compound ops need the current value
        // an array element has to be loaded first
        Value current = dest;
        if (isElement && op != robusta.Token.Kind.ASSIGN) {
            Variable loaded = newTemp(type);
            emit(new Load(nextId(), loaded, dest));
            current = loaded;
        }

        Value result = rhs;
        switch (op) {
            case ASSIGN -> { }
            case ADD_ASSIGN -> {
                Variable sum = newTemp(type);
                emit(new Add(nextId(), sum, current, rhs));
                result = sum;
            }
            case SUB_ASSIGN -> {
                Variable diff = newTemp(type);
                emit(new Sub(nextId(), diff, current, rhs));
                result = diff;
            }
            case MUL_ASSIGN -> {
                Variable prod = newTemp(type);
                emit(new Mul(nextId(), prod, current, rhs));
                result = prod;
            }
            case DIV_ASSIGN -> {
                Variable quot = newTemp(type);
                emit(new Div(nextId(), quot, current, rhs));
                result = quot;
            }
            case MOD_ASSIGN -> {
                Variable rem = newTemp(type);
                emit(new Mod(nextId(), rem, current, rhs));
                result = rem;
            }
            case POW_ASSIGN -> {
                Variable pow = newTemp(type);
                emit(new Pow(nextId(), pow, current, rhs));
                result = pow;
            }
            default -> throw new UnsupportedOperationException("TODO assign op " + op);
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
        // noop
    }

    @Override
    public void visit (FunctionCall node) {
        // TODO built-ins (read/write/...) get their own TAC; otherwise resolve the overload and emit call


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
        currentBlock.addSuccessor(body);
        currentBlock.addSuccessor(exit);
        branchIfFalse(node.condition(), exit);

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
        currentCFG = forest.newFunction(node.symbol());
        currentBlock = currentCFG.entry();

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

        // one CFG per function
        node.functions().accept(this);

        // main
        currentCFG = forest.newMain(node.main());
        currentBlock = currentCFG.entry();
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
