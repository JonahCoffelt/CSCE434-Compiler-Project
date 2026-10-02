package robusta;

import java.util.EnumSet;

public enum NonTerminal {

    // This enum has nonterminal FIRST sets for grammar

    // EnumSet.of() gives you a highly optimized, flat, read-only, internal, immutable data structure that takes up significantly
    // less memory than a standard HashSet or TreeSet and is inherently thread-safe.

    // mathy stuff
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

    // assign ops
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
        Token.Kind.INT,
        Token.Kind.FLOAT,
        Token.Kind.BOOL
    )),

    // literals
    BOOL_LIT(EnumSet.of(
        Token.Kind.TRUE,
        Token.Kind.FALSE
    )),
    INTEGER_LIT(EnumSet.of(
        Token.Kind.INT_VAL
    )),
    FLOAT_LIT(EnumSet.of(
        Token.Kind.FLOAT_VAL
    )),
    LITERAL(union(
        BOOL_LIT.firstSet(), 
        INTEGER_LIT.firstSet(), 
        FLOAT_LIT.firstSet()
    )),

    // relation
    RELATION(EnumSet.of(
        Token.Kind.OPEN_PAREN
    )),

    // control flow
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

    // expressions
    DESIGNATOR(EnumSet.of(
        Token.Kind.IDENT
    )),
    GROUP_EXPR(union(
        LITERAL.firstSet(),
        DESIGNATOR.firstSet(),
        EnumSet.of(
            Token.Kind.NOT
        ),
        RELATION.firstSet(),
        FUNC_CALL.firstSet()
    )),
    POW_EXPR(EnumSet.copyOf(GROUP_EXPR.firstSet())),
    MULT_EXPR(EnumSet.copyOf(POW_EXPR.firstSet())),
    ADD_EXPR(EnumSet.copyOf(MULT_EXPR.firstSet())),
    REL_EXPR(EnumSet.copyOf(ADD_EXPR.firstSet())),

    // assign
    ASSIGN(EnumSet.copyOf(DESIGNATOR.firstSet())),
    
    // statement
    STATEMENT(union(
        ASSIGN.firstSet(),
        FUNC_CALL.firstSet(),
        IF_STAT.firstSet(),
        WHILE_STAT.firstSet(),
        REPEAT_STAT.firstSet(),
        RETURN_STAT.firstSet()
    )),
    STAT_SEQ(EnumSet.copyOf(STATEMENT.firstSet())),

    // declarations
    TYPE_DECL(EnumSet.copyOf(TYPE.firstSet())),
    VAR_DECL(EnumSet.copyOf(TYPE_DECL.firstSet())),
    PARAM_TYPE(EnumSet.copyOf(TYPE.firstSet())),
    PARAM_DECL(EnumSet.copyOf(PARAM_TYPE.firstSet())),
    FORMAL_PARAM(EnumSet.of(
        Token.Kind.OPEN_PAREN
    )),
    FUNC_BODY(EnumSet.of(
        Token.Kind.OPEN_BRACE
    )),
    FUNC_DECL(EnumSet.of(
        Token.Kind.FUNC
    )),

    // start symbol
    COMPUTATION(EnumSet.of(
        Token.Kind.MAIN
    ));
    
    private final EnumSet<Token.Kind> firstSet;

    private NonTerminal (EnumSet<Token.Kind> set) {
        firstSet = set;
    }

    @SafeVarargs
    private static EnumSet<Token.Kind> union(EnumSet<Token.Kind>... sets) {
        EnumSet<Token.Kind> result = EnumSet.noneOf(Token.Kind.class);
        for (EnumSet<Token.Kind> set : sets) {
            result.addAll(set);
        }
        return result;
    }

    public final EnumSet<Token.Kind> firstSet () {
        return firstSet;
    }
}