package robusta;

import ast.*;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import types.*;

public class Compiler {

    // Error Reporting ============================================================
    private final StringBuilder errorBuffer = new StringBuilder();

    private String reportSyntaxError (NonTerminal nt) {
        String message = "SyntaxError(" + lineNumber() + "," + charPosition() + ")[Expected a token from " + nt.name() + " but got " + currentToken.kind + ".]";
        errorBuffer.append(message);
        errorBuffer.append("\n");
        return message;
    }

    private String reportSyntaxError (Token.Kind kind) {
        String message = "SyntaxError(" + lineNumber() + "," + charPosition() + ")[Expected " + kind + " but got " + currentToken.kind + ".]";
        errorBuffer.append(message);
        errorBuffer.append("\n");
        return message;
    }

    public String errorReport () {
        return errorBuffer.toString();
    }

    public boolean hasError () {
        return errorBuffer.length() != 0;
    }

    // records an exception from the IR, optimization, RA or codegen phase
    private void reportPhaseError (String phase, RuntimeException e) {
        String message = phase + "Error[" + e.getMessage() + "]";
        errorBuffer.append(message);
        errorBuffer.append("\n");
    }

    private class QuitParseException extends RuntimeException {
        private static final long serialVersionUID = 1L;
        public QuitParseException (String errorMessage) {
            super(errorMessage);
        }
    }

    private int lineNumber () {
        return currentToken.lineNumber();
    }

    private int charPosition () {
        return currentToken.charPosition();
    }

    // Compiler ===================================================================
    private final Scanner scanner;
    private Token currentToken;
    private ast.AST ast;

    private int numDataRegisters; // available registers are [1..numDataRegisters]
    private final List<Integer> instructions;

    // Need to map from IDENT to memory offset

    public Compiler (Scanner scanner, int numRegs) {
        this.scanner = scanner;
        currentToken = this.scanner.next();
        numDataRegisters = numRegs;
        instructions = new ArrayList<>();
    }

    public ast.AST genAST () {
        initSymbolTable();
        Computation root = null;
        try {
            root = computation();
            // functions may be called before they are declared, so check calls last
            for (Token ident : calledFunctions) {
                if (symbolTable.lookupAll(ident.lexeme()).isEmpty()) {
                    reportResolveSymbolError(ident.lexeme(), ident.lineNumber(), ident.charPosition());
                }
            }
        }
        catch (QuitParseException q) {
            // errors already recorded
        }
        if (root == null) {
            return null;
        }
        ast = new ast.AST(root);
        return ast;
    }
    
    public void interpret(InputStream in) {
        Interpreter interpreter = new Interpreter(in);
        interpreter.interpret(ast != null ? ast : genAST());
    }

    // IR ========================================================================
    private ir.cfg.CFGForest cfgs;

    // returns null when IR generation fails, the error is in errorReport
    public ir.cfg.CFGForest genIR (ast.AST ast) {
        try {
            cfgs = new ir.IRGenerator().generate(ast);
        }
        catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException e) {
            reportPhaseError("IR", e);
            cfgs = null;
        }
        return cfgs;
    }

    // returns null when a pass fails, the error is in errorReport
    public String optimization (List<String> optStrings, boolean isLoop, boolean isMax) {
        if (hasError()) return null;
        try {
            return runOptimization(optStrings, isLoop, isMax);
        }
        catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException e) {
            reportPhaseError("Optimization", e);
            return null;
        }
    }

    private String runOptimization (List<String> optStrings, boolean isLoop, boolean isMax) {
        List<String> passes = isMax ? ir.cfg.IROptimizer.ALL : optStrings;
        String mode = isMax ? "-max" : isLoop ? "-loop" : null;
        ir.cfg.OptimizationLog.start(scanner.sourceFileName(), passes, mode);
        int liveBefore = liveInstructions();

        boolean changed;
        do {
            changed = false;
            ir.cfg.OptimizationLog.startRound();
            for (String opt : passes) {
                ir.cfg.OptimizationLog.startPass(opt);
                // works on the whole program, not one function
                if (opt.equals("inl")) {
                    changed |= cfgs.applyFunctionInlining();
                    continue;
                }
                if (opt.equals("ofe")) {
                    changed |= new ir.cfg.OrphanFunctionElimination().apply(cfgs);
                    continue;
                }
                for (ir.cfg.CFG cfg : cfgs) {
                    changed |= new ir.cfg.IROptimizer(cfg).apply(opt);
                }
            }
        } while ((isLoop || isMax) && changed);

        String record = ir.cfg.OptimizationLog.finish(liveBefore, liveInstructions());
        if (!passes.isEmpty()) {
            writeRecord(record, optStrings, isLoop, isMax);
        }
        return cfgs.asDotGraph();
    }

    // non-eliminated TACs in the whole program
    private int liveInstructions () {
        int count = 0;
        for (ir.cfg.CFG cfg : cfgs) {
            for (ir.cfg.BasicBlock block : cfg.blocks()) {
                for (ir.tac.TAC tac : block.instructions()) {
                    if (!tac.isEliminated()) count++;
                }
            }
        }
        return count;
    }

    // record_<test>_<passes>[_loop].txt (or record_<test>_max.txt) next to the source file
    private void writeRecord (String record, List<String> optStrings, boolean isLoop, boolean isMax) {
        java.io.File source = new java.io.File(scanner.sourceFileName());
        String name = source.getName();
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);

        String suffix = isMax ? "max" : String.join("_", optStrings) + (isLoop ? "_loop" : "");
        java.io.File file = new java.io.File(source.getAbsoluteFile().getParentFile(), "record_" + name + "_" + suffix + ".txt");
        try (java.io.PrintWriter out = new java.io.PrintWriter(file)) {
            out.print(record);
        } catch (java.io.IOException e) {
            System.err.println("Could not write optimization record: " + file);
        }
    }

    // DLX ======================================================================

    private List<code_gen.instructions.DLXInstruction> dlxProgram;
    private int[] dlxWords;

    // register allocation of every function, filled by regAlloc
    private java.util.Map<ir.cfg.CFG, ra.Allocations> allocations;

    // out of SSA -> register allocation (may insert spill loads/stores into the CFGs)
    public void regAlloc (int numRegs) {
        if (hasError()) return;
        numDataRegisters = numRegs;
        allocations = new java.util.HashMap<>();
        try {
            for (ir.cfg.CFG cfg : cfgs) {
                cfg.convertFromSSA();
                ra.RA ra = new ra.RA();
                ra.allocate(cfg, numRegs);
                allocations.put(cfg, ra.allocs());
            }
        }
        catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException e) {
            reportPhaseError("RegAlloc", e);
            allocations = null;
        }
    }

    // emission to machine words after regAlloc, empty when any phase failed
    public int[] genCode () {
        if (allocations == null) {
            regAlloc(numDataRegisters);
        }
        if (hasError()) return new int[0];
        try {
            dlxProgram = new code_gen.DLXEmitter(allocations).emit(cfgs);
            dlxWords = dlxProgram.stream().mapToInt(code_gen.instructions.DLXInstruction::getByteCode).toArray();
        }
        catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException e) {
            reportPhaseError("CodeGen", e);
            dlxProgram = null;
            dlxWords = new int[0];
        }
        return dlxWords;
    }

    // writes <basePath>.asm (readable) and <basePath>.o (big-endian 32-bit words); call after genCode
    public void writeCode (String basePath) throws java.io.IOException {
        try (java.io.PrintWriter asm = new java.io.PrintWriter(basePath + ".asm")) {
            for (code_gen.instructions.DLXInstruction instr : dlxProgram) {
                asm.println(instr);
            }
        }
        try (java.io.DataOutputStream obj = new java.io.DataOutputStream(
                new java.io.BufferedOutputStream(new java.io.FileOutputStream(basePath + ".o")))) {
            for (int word : dlxWords) {
                obj.writeInt(word);
            }
        }
    }

    public int[] compile () {
        initSymbolTable();
        try {
            computation();
            return instructions.stream().mapToInt(Integer::intValue).toArray();
        }
        catch (QuitParseException q) {
            return new ArrayList<Integer>().stream().mapToInt(Integer::intValue).toArray();
        }
    }

    // SymbolTable Management =====================================================
    private SymbolTable symbolTable;

    private final List<Token> calledFunctions = new ArrayList<>();

    private void initSymbolTable () {
        symbolTable = new SymbolTable();
    }

    private void enterScope () {
        symbolTable.enter();
    }

    private void exitScope () {
        symbolTable.exit();
    }

    private Symbol tryResolveVariable (Token ident) {
        try {
            return symbolTable.lookup(ident.lexeme());
        }
        catch (SymbolNotFoundError e) {
            reportResolveSymbolError(ident.lexeme(), ident.lineNumber(), ident.charPosition());
            return new Symbol(ident, new ErrorType("unknown symbol"));
        }
    }

    private Symbol tryDeclareVariable (Token ident, Type type) {
        try {
            return symbolTable.insert(ident, type);
        }
        catch (RedeclarationError e) {
            reportDeclareSymbolError(ident.lexeme(), ident.lineNumber(), ident.charPosition());
            return new Symbol(ident, type);
        }       
    }

    private Symbol tryDeclareFunction (Token ident, FuncType funcType) {
        try {
            return symbolTable.insert(ident, funcType);
        }
        catch (RedeclarationError e) {
            reportDeclareSymbolError(ident.lexeme(), ident.lineNumber(), ident.charPosition());
            return new Symbol(ident, funcType);
        }
    }

    private String reportResolveSymbolError (String name, int lineNum, int charPos) {
        String message = "ResolveSymbolError(" + lineNum + "," + charPos + ")[Could not find " + name + ".]";
        errorBuffer.append(message);
        errorBuffer.append("\n");
        return message;
    }

    private String reportDeclareSymbolError (String name, int lineNum, int charPos) {
        String message = "DeclareSymbolError(" + lineNum + "," + charPos + ")[" + name + " already exists.]";
        errorBuffer.append(message);
        errorBuffer.append("\n");
        return message;
    }


    // Helper Methods =============================================================
    private boolean have (Token.Kind kind) {
        return currentToken.is(kind);
    }

    private boolean have (NonTerminal nt) {
        return nt.firstSet().contains(currentToken.kind);
    }

    private boolean accept (Token.Kind kind) {
        if (have(kind)) {
            try {
                currentToken = scanner.next();
            }
            catch (NoSuchElementException e) {
                if (!kind.equals(Token.Kind.EOF)) {
                    String errorMessage = reportSyntaxError(kind);
                    throw new QuitParseException(errorMessage);
                }
            }
            return true;
        }
        return false;
    }

    private boolean accept (NonTerminal nt) {
        if (have(nt)) {
            currentToken = scanner.next();
            return true;
        }
        return false;
    }

    private boolean expect (Token.Kind kind) {
        if (accept(kind)) {
            return true;
        }
        String errorMessage = reportSyntaxError(kind);
        throw new QuitParseException(errorMessage);
    }

    private boolean expect (NonTerminal nt) {
        if (accept(nt)) {
            return true;
        }
        String errorMessage = reportSyntaxError(nt);
        throw new QuitParseException(errorMessage);
    }

    private Token expectRetrieve (Token.Kind kind) {
        Token tok = currentToken;
        if (accept(kind)) {
            return tok;
        }
        String errorMessage = reportSyntaxError(kind);
        throw new QuitParseException(errorMessage);
    }

    private Token expectRetrieve (NonTerminal nt) {
        Token tok = currentToken;
        if (accept(nt)) {
            return tok;
        }
        String errorMessage = reportSyntaxError(nt);
        throw new QuitParseException(errorMessage);
    }


// Grammar Rules ==============================================================

    // function for matching rule that only expects nonterminal's FIRST set
    private Token matchNonTerminal (NonTerminal nt) {
        return expectRetrieve(nt);
    }

    // literal = integerLit | floatLit
    private Token literal () {
        return matchNonTerminal(NonTerminal.LITERAL);
    }

    private Type type () {
        Token tok = matchNonTerminal(NonTerminal.TYPE);
        return switch (tok.kind()) {
            case INT -> new IntType();
            case FLOAT -> new FloatType();
            case BOOL -> new BoolType();
            default -> throw new RuntimeException("invalid type token: " + tok);
        };
    }


    private Type typeDecl () {
        Type t = type();

        // handle array types
        while (have(Token.Kind.OPEN_BRACKET)) {
            expect(Token.Kind.OPEN_BRACKET);
            Token sizeTok = expectRetrieve(Token.Kind.INT_VAL);
            int size = Integer.parseInt(sizeTok.lexeme());
            expect(Token.Kind.CLOSE_BRACKET);
            t = new ArrayType(t, size);
        }

        return t;
    }

    private Type paramType () {
        Type t = type();

        // handle array types
        while (have(Token.Kind.OPEN_BRACKET)) {
            expect(Token.Kind.OPEN_BRACKET);
            expect(Token.Kind.CLOSE_BRACKET);
            t = new ArrayType(t, null); // no size 
        }

        return t;
    }

    private Symbol paramDecl () {
        Type t = paramType();
        Token ident = expectRetrieve(Token.Kind.IDENT);
        return new Symbol(ident, t);
    }

    private List<Symbol> formalParam () {
        expect(Token.Kind.OPEN_PAREN);
        List<Symbol> params = new ArrayList<>();

        if (have(NonTerminal.PARAM_DECL)) {
            params.add(paramDecl());

            // multiple params
            while (have(Token.Kind.COMMA)) {
                expect(Token.Kind.COMMA);
                params.add(paramDecl());
            }
        }
        expect(Token.Kind.CLOSE_PAREN);
        return params;
    }

    // L-value: address / indexed location (no Dereference)
    private Expression designatorLValue () {
        Token ident = expectRetrieve(Token.Kind.IDENT);
        Symbol sym = tryResolveVariable(ident);
        Token nameTok = sym.token();
        
        Expression expr = new AddressOf(nameTok.lineNumber(), nameTok.charPosition(), sym);
        List<Expression> indices = new ArrayList<>();
        while (have(Token.Kind.OPEN_BRACKET)) {
            expect(Token.Kind.OPEN_BRACKET);
            indices.add(relExpr());
            expect(Token.Kind.CLOSE_BRACKET);
        }
        // apply the last index first, matching typeDecl (outermost ArrayType holds the last size)
        for (int i = indices.size() - 1; i >= 0; i--) {
            expr = new ArrayIndex(lineNumber(), charPosition(), expr, indices.get(i));
        }
        return expr;
    }

    // R-value use of a designator
    private Expression designator () {
        Expression lval = designatorLValue();
        return new Dereference(lineNumber(), charPosition(), lval);
    }

    private Expression groupExpr () {
        if (have(NonTerminal.LITERAL)) {
            return Node.newLiteral(literal());
        } else if (have(NonTerminal.DESIGNATOR)) {
            return designator();
        } else if (have(Token.Kind.NOT)) {
            Token op = expectRetrieve(Token.Kind.NOT);
            Expression expr = relExpr();
            return new LogicalNot(op.lineNumber(), op.charPosition(), expr, op);
        } else if (have(NonTerminal.RELATION)) {
            return relation();
        } else if (have(NonTerminal.FUNC_CALL)) {
            return funcCall();
        } else {
            String errorMessage = reportSyntaxError(NonTerminal.GROUP_EXPR);
            throw new QuitParseException(errorMessage);
        }
    }

    private Expression powExpr() {
        Expression left = groupExpr();
        while (have(NonTerminal.POW_OP)) {
            Token op = expectRetrieve(NonTerminal.POW_OP);
            Expression right = groupExpr();
            left = Node.newExpression(left, op, right);
        }
        return left;
    }

    private Expression mulExpr () {
        Expression left = powExpr();
        while (have(NonTerminal.MUL_OP)) {
            Token op = expectRetrieve(NonTerminal.MUL_OP);
            Expression right = powExpr();
            left = Node.newExpression(left, op, right);
        }
        return left;
    }

    private Expression addExpr () {
        Expression left = mulExpr();
        while (have(NonTerminal.ADD_OP) || haveNegativeNumber()) {
            Token op = haveNegativeNumber() ? splitNegativeNumber() : expectRetrieve(NonTerminal.ADD_OP);
            Expression right = mulExpr();
            left = Node.newExpression(left, op, right);
        }
        return left;
    }

    // check for rhs negative-subtraction case
    private boolean haveNegativeNumber () {
        return (have(Token.Kind.INT_VAL) || have(Token.Kind.FLOAT_VAL)) && currentToken.lexeme().startsWith("-");
    }

    // convert negative on rhs to subtraction
    private Token splitNegativeNumber () {
        Token minus = new Token("-", currentToken.lineNumber(), currentToken.charPosition());
        Token number = new Token(currentToken.lexeme().substring(1), currentToken.lineNumber(), currentToken.charPosition() + 1);
        number.kind = currentToken.kind;
        currentToken = number;
        return minus;
    }

    private Expression relExpr () {
        Expression left = addExpr();
        while (have(NonTerminal.REL_OP)) {
            Token op = expectRetrieve(NonTerminal.REL_OP);
            Expression right = addExpr();
            left = Node.newExpression(left, op, right);
        }
        return left;
    }

    private Expression relation () {
        expect(Token.Kind.OPEN_PAREN);
        Expression expr = relExpr();
        expect(Token.Kind.CLOSE_PAREN);
        return expr;
    }

    private Assignment assign () {
        int line = lineNumber();
        int pos = charPosition();
        Expression lhs = designatorLValue();
        
        if (have(NonTerminal.ASSIGN_OP)) {
            Token op = expectRetrieve(NonTerminal.ASSIGN_OP);
            Expression rhs = relExpr();
            return new Assignment(line, pos, lhs, op, rhs);
        } else if (have(NonTerminal.UNARY_OP)) {
            Token op = expectRetrieve(NonTerminal.UNARY_OP);
            return new Assignment(line, pos, lhs, op, null);
        } else {
            String errorMessage = reportSyntaxError(NonTerminal.ASSIGN);
            throw new QuitParseException(errorMessage);
        }
    }
    
    private FunctionCall funcCall () {
        int line = lineNumber();
        int pos = charPosition();
        expect(Token.Kind.CALL);
        Token ident = expectRetrieve(Token.Kind.IDENT);
        calledFunctions.add(ident);
        expect(Token.Kind.OPEN_PAREN);

        ArgumentList args = new ArgumentList(line, pos);
        if (have(NonTerminal.REL_EXPR)) {

            // first argument
            Expression arg = relExpr();
            args.addArgument(arg);

            // multiple arguments
            while (have(Token.Kind.COMMA)) {
                expect(Token.Kind.COMMA);
                arg = relExpr();
                args.addArgument(arg);
            }
        }
        expect(Token.Kind.CLOSE_PAREN);
        return new FunctionCall(line, pos, ident, args);
    }

    private IfStatement ifStat () {
        int line = lineNumber();
        int pos = charPosition();
        expect(Token.Kind.IF);
        Expression condition = relation();
        expect(Token.Kind.THEN);
        StatementSequence thenSequence = statSeq();

        StatementSequence elseSequence = null;
        if (have(Token.Kind.ELSE)) {
            expect(Token.Kind.ELSE);
            elseSequence = statSeq();
        }

        expect(Token.Kind.FI);
        return new IfStatement(line, pos, condition, thenSequence, elseSequence);    
    }

    private WhileStatement whileStat () {
        int line = lineNumber();
        int pos = charPosition();

        expect(Token.Kind.WHILE);
        Expression condition = relation();
        expect(Token.Kind.DO);
        StatementSequence body = statSeq();
        expect(Token.Kind.OD);
        return new WhileStatement(line, pos, condition, body);
    }

    private RepeatStatement repeatStat () {
        int line = lineNumber();
        int pos = charPosition();

        expect(Token.Kind.REPEAT);
        StatementSequence body = statSeq();
        expect(Token.Kind.UNTIL);
        Expression condition = relation();
        return new RepeatStatement(line, pos, condition, body);
    }

    private ReturnStatement returnStat () {
        int line = lineNumber();
        int pos = charPosition();
        expect(Token.Kind.RETURN);
        Expression expr = null;

        // non-void return
        if (have(NonTerminal.REL_EXPR)) {
            expr = relExpr();
        }
        return new ReturnStatement(line, pos, expr);
    }

    private Statement statement () {
        if (have(NonTerminal.ASSIGN)) {
            return assign();
        } else if (have(NonTerminal.FUNC_CALL)) {
            return funcCall();
        } else if (have(NonTerminal.IF_STAT)) {
            return ifStat();
        } else if (have(NonTerminal.WHILE_STAT)) {
            return whileStat();
        } else if (have(NonTerminal.REPEAT_STAT)) {
            return repeatStat();
        } else if (have(NonTerminal.RETURN_STAT)) {
            return returnStat();
        } else {
            String errorMessage = reportSyntaxError(NonTerminal.STATEMENT);
            throw new QuitParseException(errorMessage);
        }
    }

    private StatementSequence statSeq () {
        StatementSequence sequence = new StatementSequence(lineNumber(), charPosition());

        // first statement
        Statement stmt = statement();
        sequence.addStatement(stmt);
        expect(Token.Kind.SEMICOLON);

        // multiple statements
        while (have(NonTerminal.STATEMENT)) {
            stmt = statement();
            sequence.addStatement(stmt);
            expect(Token.Kind.SEMICOLON);
        }

        return sequence;
    }

    private DeclarationList varDecl () {
        DeclarationList list = new DeclarationList(lineNumber(), charPosition());

        // first variable declaration
        Type type = typeDecl();
        Token ident = expectRetrieve(Token.Kind.IDENT);
        Symbol symbol = tryDeclareVariable(ident, type);
        list.addDeclaration(new VariableDeclaration(lineNumber(), charPosition(), symbol));

        // multiple variable declarations
        while (have(Token.Kind.COMMA)) {
            expect(Token.Kind.COMMA);
            ident = expectRetrieve(Token.Kind.IDENT);
            symbol = tryDeclareVariable(ident, type);
            list.addDeclaration(new VariableDeclaration(lineNumber(), charPosition(), symbol));
        }

        expect(Token.Kind.SEMICOLON);
        return list;
    }
    
    private FunctionBody funcBody (List<Symbol> params) {
        expect(Token.Kind.OPEN_BRACE);
        enterScope();

        for (int i = 0; i < params.size(); i++) {
            Symbol p = params.get(i);
            params.set(i, tryDeclareVariable(p.token(), p.type()));
        }

        DeclarationList varDecls = new DeclarationList(lineNumber(), charPosition());
        while (have(NonTerminal.VAR_DECL)) {
            varDecls.extend(varDecl());
        }

        // body
        StatementSequence body = statSeq();

        exitScope();
        expect(Token.Kind.CLOSE_BRACE);
        expect(Token.Kind.SEMICOLON);
        return new FunctionBody(lineNumber(), charPosition(), varDecls, body);
    }

    private FunctionDeclaration funcDecl () {
        int line = lineNumber();
        int pos = charPosition();
        expect(Token.Kind.FUNC);
        Token nameTok = expectRetrieve(Token.Kind.IDENT);
        List<Symbol> params = formalParam();
        expect(Token.Kind.COLON);

        Type returnType;
        if (have(NonTerminal.TYPE)) {
            returnType = type();
        } else if (have(Token.Kind.VOID)) {
            expect(Token.Kind.VOID);
            returnType = new VoidType();
        } else {
            String errorMessage = reportSyntaxError(NonTerminal.FUNC_DECL);
            throw new QuitParseException(errorMessage);
        }

        TypeList paramTypes = new TypeList();
        for (Symbol p : params) {
            paramTypes.append(p.type());
        }
        FuncType funcType = new FuncType(paramTypes, returnType);
        Symbol funcSym = tryDeclareFunction(nameTok, funcType);

        FunctionBody body = funcBody(params);
        return new FunctionDeclaration(line, pos, funcSym, params, body);
    }

    private Computation computation () {
        int line = lineNumber();
        int pos = charPosition();
        Symbol mainSym = new Symbol(Token.PRE_DEF_IDENT("main"), new FuncType(new TypeList(), new VoidType()));

        expect(Token.Kind.MAIN);

        DeclarationList varDecls = new DeclarationList(line, pos);
        while (have(NonTerminal.VAR_DECL)) {
            varDecls.extend(varDecl());
        }

        DeclarationList funcDecls = new DeclarationList(line, pos);
        while (have(NonTerminal.FUNC_DECL)) {
            funcDecls.addDeclaration(funcDecl());
        }

        expect(Token.Kind.OPEN_BRACE);
        StatementSequence body = statSeq();
        expect(Token.Kind.CLOSE_BRACE);
        expect(Token.Kind.PERIOD);

        return new Computation(line, pos, mainSym, varDecls, funcDecls, body);
    }
}