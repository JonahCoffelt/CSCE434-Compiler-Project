package robusta;

import java.util.HashMap;
import java.util.Map;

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

        private final String defaultLexeme;

        // map for looking up Kind by lexeme
        private static final Map<String, Kind> BY_LEXEME = new HashMap<>();
        static {
            for (Kind kind : values()) {
                if (kind.hasStaticLexeme()) {
                    BY_LEXEME.put(kind.defaultLexeme, kind);
                }
            }
        }

        Kind () {
            defaultLexeme = null;
        }

        Kind (String lexeme) {
            defaultLexeme = lexeme;
        }

        public boolean hasStaticLexeme () {
            return defaultLexeme != null;
        }

        public static Kind fromLexeme (String lexeme) {
            return BY_LEXEME.get(lexeme);
        }

        public String getLexeme(){
            return this.defaultLexeme;
        }

        public static boolean matches (String lexeme) {
            return fromLexeme(lexeme) != null;
        }

    }

    private int lineNum;
    private int charPos;
    Kind kind;  // package-private
    private String lexeme = "";

    // functions for handling special cases (EOF below)
    public static Token EOF (int lineNum, int charPos) {
        Token token = new Token(lineNum, charPos);
        token.kind = Kind.EOF;
        token.lexeme = "//<-EOF->//";
        return token;
    }

    // ints
    public static Token INT_VAL (int value, int lineNum, int charPos) {
        return INT_VAL(String.valueOf(value), lineNum, charPos);
    }

    public static Token INT_VAL (String lexeme, int lineNum, int charPos) {
        Token token = new Token(lineNum, charPos);
        token.kind = Kind.INT_VAL;
        token.lexeme = lexeme;
        return token;
    }

    // floats
    public static Token FLOAT_VAL (float value, int lineNum, int charPos) {
        return FLOAT_VAL(String.valueOf(value), lineNum, charPos);
    }

    public static Token FLOAT_VAL (String lexeme, int lineNum, int charPos) {
        Token token = new Token(lineNum, charPos);
        token.kind = Kind.FLOAT_VAL;
        token.lexeme = lexeme;
        return token;
    }
    
    public static Token IDENT (String value, int lineNum, int charPos) {
        Token token = new Token(lineNum, charPos);
        token.kind = Kind.IDENT;
        token.lexeme = value;
        return token;
    }

    
    public static Token PRE_DEF_IDENT (String name) {
        return IDENT(name, -1, -1);
    }

    public static Token ERROR (String value, int lineNum, int charPos) {
        Token token = new Token(lineNum, charPos);
        token.kind = Kind.ERROR;
        token.lexeme = value;
        return token;
    }

    // generic constructors
    private Token (int lineNum, int charPos) {
        this.lineNum = lineNum;
        this.charPos = charPos;        
        this.kind = Kind.ERROR; // no lexeme provide, signal error
        this.lexeme = "No Lexeme Given";
    }

    public Token (String lexeme, int lineNum, int charPos) {
        this.lineNum = lineNum;
        this.charPos = charPos;
        this.lexeme = lexeme;
        this.kind = Kind.fromLexeme(lexeme);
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

    @Override
    public String toString () {
        return "Line: " + lineNum + ", Char: " + charPos + ", Lexeme: " + lexeme;
    }
}
