package robusta;


import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.io.InputStream;

import ast.AST;
import ast.Computation;

// robusta imports
import robusta.Scanner;
import robusta.Symbol;
import robusta.Token;
import robusta.NonTerminal;

public class Compiler {

    // Error Reporting ============================================================
    private StringBuilder errorBuffer = new StringBuilder();

    private String reportSyntaxError (NonTerminal nt) {
        String message = "SyntaxError(" + lineNumber() + "," + charPosition() + ")[Expected a token from " + nt.name() + " but got " + currentToken.kind + ".]";
        errorBuffer.append(message + "\n");
        return message;
    }

    private String reportSyntaxError (Token.Kind kind) {
        String message = "SyntaxError(" + lineNumber() + "," + charPosition() + ")[Expected " + kind + " but got " + currentToken.kind + ".]";
        errorBuffer.append(message + "\n");
        return message;
    }

    public String errorReport () {
        return errorBuffer.toString();
    }

    public boolean hasError () {
        return errorBuffer.length() != 0;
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
    private Scanner scanner;
    private Token currentToken;

    private int numDataRegisters; // available registers are [1..numDataRegisters]
    private List<Integer> instructions;

    // Need to map from IDENT to memory offset

    public Compiler (Scanner scanner, int numRegs) {
        this.scanner = scanner;
        currentToken = this.scanner.next();
        numDataRegisters = numRegs;
        instructions = new ArrayList<>();
    }

    //TODO
    public ast.AST genAST() {
        return new ast.AST();
    }
    
    public void interpret(InputStream in) {
        initSymbolTable();
        try {
            computation();
        }
        catch (QuitParseException q) {
            // too verbose
            // errorBuffer.append("SyntaxError(" + lineNumber() + "," + charPosition() + ")");
            // errorBuffer.append("[Could not complete parsing.]");
        }
    }

    public int[] compile () {
        initSymbolTable();
        try {
            computation();
            return instructions.stream().mapToInt(Integer::intValue).toArray();
        }
        catch (QuitParseException q) {
            // errorBuffer.append("SyntaxError(" + lineNumber() + "," + charPosition() + ")");
            // errorBuffer.append("[Could not complete parsing.]");
            return new ArrayList<Integer>().stream().mapToInt(Integer::intValue).toArray();
        }
    }

    // SymbolTable Management =====================================================
    private SymbolTable symbolTable;

    private void initSymbolTable () {
        throw new RuntimeException("implement initSymbolTable");
    }

    private void enterScope () {
        throw new RuntimeException("implement enterScope");
    }

    private void exitScope () {
        throw new RuntimeException("implement exitScope");
    }

    private Symbol tryResolveVariable (Token ident) {
        //TODO: Try resolving variable, handle SymbolNotFoundError
    }

    private Symbol tryDeclareVariable (Token ident) {
        //TODO: Try declaring variable, handle RedeclarationError
    }

    private String reportResolveSymbolError (String name, int lineNum, int charPos) {
        String message = "ResolveSymbolError(" + lineNum + "," + charPos + ")[Could not find " + name + ".]";
        errorBuffer.append(message + "\n");
        return message;
    }

    private String reportDeclareSymbolError (String name, int lineNum, int charPos) {
        String message = "DeclareSymbolError(" + lineNum + "," + charPos + ")[" + name + " already exists.]";
        errorBuffer.append(message + "\n");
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

    // TODO: copy operators and type grammar rules from Compiler

    // literal = integerLit | floatLit
    private Token literal () {
        return matchNonTerminal(NonTerminal.LITERAL);
    }

    // TODO: copy remaining grammar rules from Compiler and make edits to build ast

    private void powOp () {
        matchNonTerminal(NonTerminal.POW_OP);
    }
    private void mulOp () {
        matchNonTerminal(NonTerminal.MUL_OP);
    }
    private void addOp () {
        matchNonTerminal(NonTerminal.ADD_OP);
    }
    private void relOp () {
        matchNonTerminal(NonTerminal.REL_OP);
    }
    private void assignOp () {
        matchNonTerminal(NonTerminal.ASSIGN_OP);
    }
    private void unaryOp () {
        matchNonTerminal(NonTerminal.UNARY_OP);
    }

    private void type () {
        matchNonTerminal(NonTerminal.TYPE);
    }

    private void designator () {
        expect(Token.Kind.IDENT);
        while (have(Token.Kind.OPEN_BRACKET)) {
            expect(Token.Kind.OPEN_BRACKET);
            relExpr();
            expect(Token.Kind.CLOSE_BRACKET);
        }
    }

    private void groupExpr () {
        if (have(NonTerminal.LITERAL)) {
            literal();
        } else if (have(NonTerminal.DESIGNATOR)) {
            designator();
        } else if (have(Token.Kind.NOT)) {
            expect(Token.Kind.NOT);
            relExpr();
        } else if (have(NonTerminal.RELATION)) {
            relation();
        } else if (have(NonTerminal.FUNC_CALL)) {
            funcCall();
        } else {
            String errorMessage = reportSyntaxError(NonTerminal.GROUP_EXPR);
            throw new QuitParseException(errorMessage);
        }
    }
    private void powExpr () {
        groupExpr();
        while (have(NonTerminal.POW_OP)) {
            powOp();
            groupExpr();
        }
    }
    private void mulExpr () {
        powExpr();
        while (have(NonTerminal.MUL_OP)) {
            mulOp();
            powExpr();
        }
    }
    private void addExpr () {
        mulExpr();
        while (have(NonTerminal.ADD_OP)) {
            addOp();
            mulExpr();
        }
    }
    private void relExpr () {
        addExpr();
        while (have(NonTerminal.REL_OP)) {
            relOp();
            addExpr();
        }
    }

    private void relation () {
        expect(Token.Kind.OPEN_PAREN);
        relExpr();
        expect(Token.Kind.CLOSE_PAREN);
    }

    private void assign () {
        designator();
        if (have(NonTerminal.ASSIGN_OP)) {
            assignOp();
            relExpr();
        } else if (have(NonTerminal.UNARY_OP)) {
            unaryOp();
        } else {
            String errorMessage = reportSyntaxError(NonTerminal.ASSIGN);
            throw new QuitParseException(errorMessage);
        }
    }
    private void funcCall () {
        expect(Token.Kind.CALL);
        expect(Token.Kind.IDENT);
        expect(Token.Kind.OPEN_PAREN);
        if (have(NonTerminal.REL_EXPR)) {
            relExpr();
            while (have(Token.Kind.COMMA)) {
                expect(Token.Kind.COMMA);
                relExpr();
            }
        }
        expect(Token.Kind.CLOSE_PAREN);
    }
    private void ifStat () {
        expect(Token.Kind.IF);
        relation();
        expect(Token.Kind.THEN);
        statSeq();
        if (have(Token.Kind.ELSE)) {
            expect(Token.Kind.ELSE);
            statSeq();
        }
        expect(Token.Kind.FI);
    }
    private void whileStat () {
        expect(Token.Kind.WHILE);
        relation();
        expect(Token.Kind.DO);
        statSeq();
        expect(Token.Kind.OD);
    }
    private void repeatStat () {
        expect(Token.Kind.REPEAT);
        statSeq();
        expect(Token.Kind.UNTIL);
        relation();
    }
    private void returnStat () {
        expect(Token.Kind.RETURN);
        if (have(NonTerminal.REL_EXPR)) {
            relExpr();
        }
    }

    private void statement () {
        if (have(NonTerminal.ASSIGN)) {
            assign();
        } else if (have(NonTerminal.FUNC_CALL)) {
            funcCall();
        } else if (have(NonTerminal.IF_STAT)) {
            ifStat();
        } else if (have(NonTerminal.WHILE_STAT)) {
            whileStat();
        } else if (have(NonTerminal.REPEAT_STAT)) {
            repeatStat();
        } else if (have(NonTerminal.RETURN_STAT)) {
            returnStat();
        } else {
            String errorMessage = reportSyntaxError(NonTerminal.STATEMENT);
            throw new QuitParseException(errorMessage);
        }
    }
    private void statSeq () {
        statement();
        expect(Token.Kind.SEMICOLON);
        while (have(NonTerminal.STATEMENT)) {
            statement();
            expect(Token.Kind.SEMICOLON);
        }
    }

    private void typeDecl () {
        type();
        while (have(Token.Kind.OPEN_BRACKET)) {
            expect(Token.Kind.OPEN_BRACKET);
            expect(Token.Kind.INT_VAL);
            expect(Token.Kind.CLOSE_BRACKET);
        }
    }
    private void varDecl () {
        typeDecl();
        expect(Token.Kind.IDENT);
        while (have(Token.Kind.COMMA)) {
            expect(Token.Kind.COMMA);
            expect(Token.Kind.IDENT);
        }
        expect(Token.Kind.SEMICOLON);
    }
    private void paramType () {
        type();
        while (have(Token.Kind.OPEN_BRACKET)) {
            expect(Token.Kind.OPEN_BRACKET);
            expect(Token.Kind.CLOSE_BRACKET);
        }
    }
    private void paramDecl () {
        paramType();
        expect(Token.Kind.IDENT);
    }
    private void formalParam () {
        expect(Token.Kind.OPEN_PAREN);
        if (have(NonTerminal.PARAM_DECL)) {
            paramDecl();
            while (have(Token.Kind.COMMA)) {
                expect(Token.Kind.COMMA);
                paramDecl();
            }
        }
        expect(Token.Kind.CLOSE_PAREN);
    }
    private void funcBody () {
        expect(Token.Kind.OPEN_BRACE);
        while (have(NonTerminal.VAR_DECL)) {
            varDecl();
        }
        statSeq();
        expect(Token.Kind.CLOSE_BRACE);
        expect(Token.Kind.SEMICOLON);
    }
    private void funcDecl () {
        expect(Token.Kind.FUNC);
        expect(Token.Kind.IDENT);
        formalParam();
        expect(Token.Kind.COLON);
        if (have(NonTerminal.TYPE)) {
            type();
        } else if (have(Token.Kind.VOID)) {
            expect(Token.Kind.VOID);
        } else {
            String errorMessage = reportSyntaxError(NonTerminal.FUNC_DECL);
            throw new QuitParseException(errorMessage);
        }
        funcBody();
    }

    private void computation () {
        
        expect(Token.Kind.MAIN);

        // deal with varDecl
        while (have(NonTerminal.VAR_DECL)) {
            varDecl();
        }
        // deal with funcDecl
        while (have(NonTerminal.FUNC_DECL)) {
            funcDecl();
        }

        expect(Token.Kind.OPEN_BRACE);
        statSeq();
        expect(Token.Kind.CLOSE_BRACE);
        expect(Token.Kind.PERIOD);       
    }

    // computation	= "main" {varDecl} {funcDecl} "{" statSeq "}" "."
    private Computation computation () {
        throw new RuntimeException("implement all grammar rules to build ast");
    }
}