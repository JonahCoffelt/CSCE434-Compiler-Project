package robusta;

import java.util.EnumSet;

public enum NonTerminal {

    // This enum has nonterminal FIRST sets for grammar

    // EnumSet.of() gives you a highly optimized, flat, read-only, internal, immutable data structure that takes up significantly
    // less memory than a standard HashSet or TreeSet and is inherently thread-safe.


    // operators
    POW_OP(EnumSet.of(
        Token.Kind.POW
    )),
    MUL_OP(EnumSet.of(
        Token.Kind.MUL,
        Token.Kind.DIV,
        Token.Kind.MOD,
        Token.Kind.AND
    )),
    ADD_OP(EnumSet.of(
        Token.Kind.ADD,
        Token.Kind.SUB,
        Token.Kind.OR
    )),
    REL_OP(EnumSet.of(
            Token.Kind.EQUAL_TO,
            Token.Kind.NOT_EQUAL,
            Token.Kind.LESS_THAN,
            Token.Kind.LESS_EQUAL,
            Token.Kind.GREATER_THAN,   
            Token.Kind.GREATER_EQUAL
    )),

    // assignment and unary operators
    ASSIGN_OP(EnumSet.of(
            Token.Kind.ASSIGN,
            Token.Kind.ADD_ASSIGN,
            Token.Kind.SUB_ASSIGN,
            Token.Kind.MUL_ASSIGN,
            Token.Kind.DIV_ASSIGN,
            Token.Kind.MOD_ASSIGN,
            Token.Kind.POW_ASSIGN
    )),
    UNARY_OP(EnumSet.of(
        Token.Kind.UNI_INC,
        Token.Kind.UNI_DEC
    )),

    // types
    TYPE(EnumSet.of(
        Token.Kind.BOOL,
        Token.Kind.INT,
        Token.Kind.FLOAT
    )),

    // literals
    BOOL_LIT(EnumSet.of(
        Token.Kind.TRUE,
        Token.Kind.FALSE
    )),
    INT_LIT(EnumSet.of(
        Token.Kind.INT_VAL
    )),
    FLOAT_LIT(EnumSet.of(
        Token.Kind.FLOAT_VAL
    )),
    LITERAL(EnumSet.of(
        Token.Kind.TRUE,
        Token.Kind.FALSE,
        Token.Kind.INT_VAL,
        Token.Kind.FLOAT_VAL
    )),

    // Expressions
    DESIGNATOR(EnumSet.of(
        Token.Kind.IDENT
    )), 
    GROUP_EXPR(EnumSet.of(
        Token.Kind.TRUE,
        Token.Kind.FALSE,
        Token.Kind.INT_VAL,
        Token.Kind.FLOAT_VAL,
        Token.Kind.IDENT,
        Token.Kind.NOT,
        Token.Kind.OPEN_PAREN,
        Token.Kind.CALL
    )),
    POW_EXPR(EnumSet.of(
        Token.Kind.TRUE,
        Token.Kind.FALSE,
        Token.Kind.INT_VAL,
        Token.Kind.FLOAT_VAL,
        Token.Kind.IDENT,
        Token.Kind.NOT,
        Token.Kind.OPEN_PAREN,
        Token.Kind.CALL
    )),
    MUL_EXPR(EnumSet.of(
        Token.Kind.TRUE,
        Token.Kind.FALSE,
        Token.Kind.INT_VAL,
        Token.Kind.FLOAT_VAL,
        Token.Kind.IDENT,
        Token.Kind.NOT,
        Token.Kind.OPEN_PAREN,
        Token.Kind.CALL
    )),
    ADD_EXPR(EnumSet.of(
        Token.Kind.TRUE,
        Token.Kind.FALSE,
        Token.Kind.INT_VAL,
        Token.Kind.FLOAT_VAL,
        Token.Kind.IDENT,
        Token.Kind.NOT,
        Token.Kind.OPEN_PAREN,
        Token.Kind.CALL
    )),
    REL_EXPR(EnumSet.of(
        Token.Kind.TRUE,
        Token.Kind.FALSE,
        Token.Kind.INT_VAL,
        Token.Kind.FLOAT_VAL,
        Token.Kind.IDENT,
        Token.Kind.NOT,
        Token.Kind.OPEN_PAREN,
        Token.Kind.CALL
    )),

    // relation
    RELATION(EnumSet.of(
        Token.Kind.OPEN_PAREN
    )),

    // statements
    ASSIGN(EnumSet.of(
        Token.Kind.IDENT
    )),
    FUNC_CALL(EnumSet.of(
        Token.Kind.CALL
    )),
    IF_STAT(EnumSet.of(
        Token.Kind.IF
    )),
    WHILE_STAT(EnumSet.of(
        Token.Kind.WHILE
    )),
    REPEAT_STAT(EnumSet.of(
        Token.Kind.REPEAT
    )),
    RETURN_STAT(EnumSet.of(
        Token.Kind.RETURN
    )),
    STATEMENT(EnumSet.of(
        Token.Kind.IDENT,
        Token.Kind.CALL,
        Token.Kind.IF,
        Token.Kind.WHILE,
        Token.Kind.REPEAT,
        Token.Kind.RETURN
    )),
    STAT_SEQ(EnumSet.of(
        Token.Kind.IDENT,
        Token.Kind.CALL,
        Token.Kind.IF,
        Token.Kind.WHILE,
        Token.Kind.REPEAT,
        Token.Kind.RETURN
    )),

    // declarations
    TYPE_DECL(EnumSet.of(
        Token.Kind.BOOL,
        Token.Kind.INT,
        Token.Kind.FLOAT
    )),
    VAR_DECL(EnumSet.of(
        Token.Kind.BOOL,
        Token.Kind.INT,
        Token.Kind.FLOAT
    )),
    PARAM_TYPE(EnumSet.of(
        Token.Kind.BOOL,
        Token.Kind.INT,
        Token.Kind.FLOAT
    )),
    PARAM_DECL(EnumSet.of(
        Token.Kind.BOOL,
        Token.Kind.INT,
        Token.Kind.FLOAT
    )),
    FORMAL_PARAM(EnumSet.of(
        Token.Kind.OPEN_PAREN
    )),
    FUNC_BODY(EnumSet.of(
        Token.Kind.OPEN_BRACE
    )),
    FUNC_DECL(EnumSet.of(
        Token.Kind.FUNC
    )),

    // computation
    COMPUTATION(EnumSet.of(
        Token.Kind.MAIN
    ));

    private final EnumSet<Token.Kind> firstSet;

    private NonTerminal (EnumSet<Token.Kind> set) {
        firstSet = set;
    }

    public final EnumSet<Token.Kind> firstSet () {
        return firstSet;
    }
}