package robusta;

import java.io.*;
import java.util.*;

public class Parser {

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

// Parser ============================================================
    private Scanner scanner;
    private Token currentToken;

    private BufferedReader reader;
    
    // TODO: add maps from Token IDENT to int/float/bool

    public Parser (Scanner scanner, InputStream in) {
        this.scanner = scanner;
        currentToken = this.scanner.next();

        reader = new BufferedReader(new InputStreamReader(in));
    }

    public void parse () {
        try {
            computation();
        }
        catch (QuitParseException q) {
            // do nothing, error message already reported
        }    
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

    // TODO: implement operators and type grammar rules

    // literal = integerLit | floatLit
    private Token literal () {
        return matchNonTerminal(NonTerminal.LITERAL);
    }

    // // designator = ident { "[" relExpr "]" }
    // private void designator () {
    //     int lineNum = lineNumber();
    //     int charPos = charPosition();

    //     Token ident = expectRetrieve(Token.Kind.IDENT);

    //     // TODO: get designated value from appropriate map from IDENT to value
        
    // }

    // TODO: implement remaining grammar rules

    // computation	= "main" {varDecl} {funcDecl} "{" statSeq "}" "."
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
}
