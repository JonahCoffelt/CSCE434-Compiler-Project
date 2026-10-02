package robusta;

public class Token {

    public enum Kind {
        // boolean operators
        AND("and"),
        OR("or"),
        NOT("not"),

        // arithmetic operators
        POW("^"),

        MUL("*"),
        DIV("/"),
        MOD("%"),

        ADD("+"),
        SUB("-"),

        // relational operators
        EQUAL_TO("=="),
        NOT_EQUAL("!="),
        LESS_THAN("<"),
        LESS_EQUAL("<="),
        GREATER_EQUAL(">="),
        GREATER_THAN(">"),

        // assignment operators
        ASSIGN("="),
        ADD_ASSIGN("+="),
        SUB_ASSIGN("-="),
        MUL_ASSIGN("*="),
        DIV_ASSIGN("/="),
        MOD_ASSIGN("%="),
        POW_ASSIGN("^="),

        // unary increment/decrement
        UNI_INC("++"),
        UNI_DEC("--"),

        // primitive types
        VOID("void"),
        BOOL("bool"),
        INT("int"),
        FLOAT("float"),

        // boolean literals
        TRUE("true"),
        FALSE("false"),

        // region delimiters
        OPEN_PAREN("("),
        CLOSE_PAREN(")"),
        OPEN_BRACE("{"),
        CLOSE_BRACE("}"),
        OPEN_BRACKET("["),
        CLOSE_BRACKET("]"),

        // field/record delimiters
        COMMA(","),
        COLON(":"),
        SEMICOLON(";"),
        PERIOD("."),

        // control flow statements
        IF("if"),
        THEN("then"),
        ELSE("else"),
        FI("fi"),

        WHILE("while"),
        DO("do"),
        OD("od"),

        REPEAT("repeat"),
        UNTIL("until"),

        CALL("call"),
        RETURN("return"),

        // keywords
        MAIN("main"),
        FUNC("function"),

        // special cases
        INT_VAL(),
        FLOAT_VAL(),
        IDENT(),

        EOF(),

        ERROR();

        private String defaultLexeme;

        Kind () {
            defaultLexeme = "";
        }

        Kind (String lexeme) {
            defaultLexeme = lexeme;
        }

        public boolean hasStaticLexeme () {
            return defaultLexeme != null;
        }

        public String getLexeme(){
            return this.defaultLexeme;
        }
        // OPTIONAL: convenience function - boolean matches (String lexeme)
        //           to report whether a Token.Kind has the given lexeme
        //           may be useful
        public boolean matches (String lexeme) {
            return this.defaultLexeme.equals(lexeme);
        }

    }

    private int lineNum;
    private int charPos;
    Kind kind;  // package-private
    private String lexeme = "";


    // TODO: implement remaining factory functions for handling special cases (EOF below)

    public static Token EOF (int lineNum, int charPos) {
        Token token = new Token(lineNum, charPos);
        token.kind = Kind.EOF;
        token.lexeme = "//<-EOF->//";
        return token;
    }
    
    public static Token ERROR (String lexeme, int lineNum, int charPos) {
        Token token = new Token(lineNum, charPos);
        token.kind = Kind.ERROR;
        token.lexeme = lexeme;
        return token;
    }

    public static Token IDENT (String lexeme, int lineNum, int charPos) {
        Token token = new Token(lineNum, charPos);
        token.kind = Kind.IDENT;
        token.lexeme = lexeme;
        return token;
    }

    public static Token INT_VAL (String lexeme, int lineNum, int charPos) {
        Token token = new Token(lineNum, charPos);
        token.kind = Kind.INT_VAL;
        token.lexeme = lexeme;
        return token;
    }
    
    public static Token FLOAT_VAL (String lexeme, int lineNum, int charPos) {
        Token token = new Token(lineNum, charPos);
        token.kind = Kind.FLOAT_VAL;
        token.lexeme = lexeme;
        return token;
    }

    private Token (int lineNum, int charPos) {
        this.lineNum = lineNum;
        this.charPos = charPos;

        // no lexeme provide, signal error
        this.kind = Kind.ERROR;
        this.lexeme = "No Lexeme Given";
    }

    public Token (String lexeme, int lineNum, int charPos) {
        this.lineNum = lineNum;
        this.charPos = charPos;
        
        // TODO: based on the given lexeme determine and set the actual kind
        this.lexeme = lexeme;

        // clear the kind
        this.kind = null;
        for (Kind k : Kind.values()) {
            if (k.matches(lexeme)) {
                this.kind = k;
                break;
            }
        }

        // If no match was fonud, use IDENT
        if (this.kind == null) {
            this.kind = Kind.IDENT;
        }
     
        // System.out.println("TK lex: <"+lexeme+"> lineNum: "+lineNum+" charPos: "+charPos);
    }

    public int lineNumber () {
        return lineNum;
    }

    public int charPosition () {
        return charPos;
    }

    public String lexeme () {
        return lexeme;
    }

    public Kind kind () {
        return kind;
    }

    public boolean is (Token.Kind kind) {
        return this.kind.equals(kind);
    } 

    // OPTIONAL: add any additional helper or convenience methods
    //           that you find make for a cleaner design

    @Override
    public String toString () {
        return "Line: " + lineNum + ", Char: " + charPos + ", Lexeme: " + lexeme;
    }
}
