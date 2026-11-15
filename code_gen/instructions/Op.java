package code_gen.instructions;

public enum Op {
    // arithmetic (F2)
    ADD(0),
    SUB(1),
    MUL(2),
    DIV(3),
    MOD(4),
    POW(5),
    CMP(6),

    // float arithmetic (F2)
    FADD(7),
    FSUB(8),
    FMUL(9),
    FDIV(10),
    FMOD(11),
    FCMP(12),

    // logic / shift (F2)
    OR(13),
    AND(14),
    BIC(15),
    XOR(16),
    LSH(17),
    ASH(18),
    CHK(19),

    // immediate arithmetic (F1)
    ADDI(20),
    SUBI(21),
    MULI(22),
    DIVI(23),
    MODI(24),
    POWI(25),
    CMPI(26),

    // float immediate (F1)
    FADDI(27),
    FSUBI(28),
    FMULI(29),
    FDIVI(30),
    FMODI(31),
    FCMPI(32),

    // immediate logic / shift (F1)
    ORI(33),
    ANDI(34),
    BICI(35),
    XORI(36),
    LSHI(37),
    ASHI(38),
    CHKI(39),

    // load / store
    LDW(40),
    LDX(41),
    POP(42),
    STW(43),
    STX(44),
    PSH(45),

    // array copy (F2)
    ARRCPY(46),

    // control
    BEQ(47),
    BNE(48),
    BLT(49),
    BGE(50),
    BLE(51),
    BGT(52),
    BSR(53),
    JSR(54),
    RET(55),

    // I/O
    RDI(56),
    RDF(57),
    RDB(58),
    WRI(59),
    WRF(60),
    WRB(61),
    WRL(62);

    private final int opcode;

    Op (int opcode) {
        this.opcode = opcode;
    }

    public int opcode () {
        return opcode;
    }
}