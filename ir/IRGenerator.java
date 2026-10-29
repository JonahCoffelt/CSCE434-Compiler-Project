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
        // TODO variable or array base: lastValue = Variable for the symbol
    }

    @Override
    public void visit (ArrayIndex node) {
        // TODO compute the element address: mul index #4, adda base offset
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
        // TODO move into a scalar, or store into an array element
    }

    // funcCall ===================================================================

    @Override
    public void visit (ArgumentList node) {
        // TODO probably unused: FunctionCall evaluates its arguments directly
    }

    @Override
    public void visit (FunctionCall node) {
        // TODO built-ins (read/write/...) get their own TAC; otherwise resolve the overload and emit call
    }

    // ifStat =====================================================================

    @Override
    public void visit (IfStatement node) {
        // TODO condition branch -> then block, else block, join block
    }

    // whileStat ==================================================================

    @Override
    public void visit (WhileStatement node) {
        // TODO header (condition) -> body -> bra header; exit block
    }

    // repeatStat =================================================================

    @Override
    public void visit (RepeatStatement node) {
        // TODO body -> condition at the bottom branches back to body; exit block
    }

    // returnStat =================================================================

    @Override
    public void visit (ReturnStatement node) {
        // TODO return [value], then jump to the function's exit block
    }

    // statSeq ====================================================================

    @Override
    public void visit (StatementSequence node) {
        // TODO visit each statement
    }

    // varDecl ====================================================================

    @Override
    public void visit (VariableDeclaration node) {
        // TODO globals go to forest.addGlobal; locals need nothing yet
    }

    // funcBody ===================================================================

    @Override
    public void visit (FunctionBody node) {
        // TODO local declarations, then the statements
    }

    // funcDecl ===================================================================

    @Override
    public void visit (FunctionDeclaration node) {
        // TODO forest.newFunction, set currentCFG/currentBlock, create the exit block, visit the body
    }

    // computation ================================================================

    @Override
    public void visit (DeclarationList node) {
        // TODO visit each declaration
    }

    @Override
    public void visit (Computation node) {
        // TODO globals, then each function, then main (forest.newMain) ending in end
    }
}
