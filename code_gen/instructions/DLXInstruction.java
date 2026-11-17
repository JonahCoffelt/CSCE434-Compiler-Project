package code_gen.instructions;

import ir.cfg.BasicBlock;
import robusta.DLX;
import robusta.Symbol;

public class DLXInstruction {

    private final Op op;
    private int a;
    private int b;
    private int c;
    private float fc;

    private int lineNumber;

    private BasicBlock target;
    private Symbol callee;

    private DLXInstruction (Op op, int a, int b, int c) {
        this.op = op;
        this.a = a;
        this.b = b;
        this.c = c;
        this.lineNumber = -1;
    }

    // Factories

    // a = b op c
    public static DLXInstruction binaryOp (Op op, int a, int b, int c) {
        return new DLXInstruction(op, a, b, c);
    }

    // a = b op float c
    public static DLXInstruction floatOp (Op op, int a, int b, float c) {
        DLXInstruction instruction = new DLXInstruction(op, a, b, 0);
        instruction.fc = c;
        return instruction;
    }

    // conditional branch on register reg to a block (BEQ..BGT)
    public static DLXInstruction branch (Op op, int reg, BasicBlock target) {
        DLXInstruction instr = new DLXInstruction(op, reg, 0, 0);
        instr.target = target;
        return instr;
    }

    // BEQ R0 target
    public static DLXInstruction jump (BasicBlock target) {
        return branch(Op.BEQ, 0, target);
    }

    // JSR to function
    public static DLXInstruction call (Symbol function) {
        DLXInstruction instr = new DLXInstruction(Op.JSR, 0, 0, 0);
        instr.callee = function;
        return instr;
    }

    // a = b  (ADD a, b, R0)
    public static DLXInstruction move (int dest, int src) {
        return binaryOp(Op.ADD, dest, src, 0);
    }

    // RET reg (RET 0 ends the program)
    public static DLXInstruction ret (int reg) {
        return new DLXInstruction(Op.RET, 0, 0, reg);
    }

    // RDI / RDF / RDB into reg
    public static DLXInstruction read (Op op, int reg) {
        return new DLXInstruction(op, reg, 0, 0);
    }

    // WRI / WRF / WRB from reg
    public static DLXInstruction write (Op op, int reg) {
        return new DLXInstruction(op, 0, reg, 0);
    }

    // WRL
    public static DLXInstruction writeNL () {
        return new DLXInstruction(Op.WRL, 0, 0, 0);
    }

    // PSH: sp += offset then M[sp] = reg
    public static DLXInstruction push (int reg, int sp, int offset) {
        return new DLXInstruction(Op.PSH, reg, sp, offset);
    }

    // POP: reg = M[sp] then sp += offset
    public static DLXInstruction pop (int reg, int sp, int offset) {
        return new DLXInstruction(Op.POP, reg, sp, offset);
    }

    // CHK / CHKI: halt if reg < 0 or reg >= c
    public static DLXInstruction check (Op op, int reg, int c) {
        return new DLXInstruction(op, reg, 0, c);
    }

    // getters and setters

    public Op op () {
        return op;
    }

    public BasicBlock target () {
        return target;
    }

    public Symbol callee () {
        return callee;
    }

    public int lineNumber () {
        return lineNumber;
    }

    public void setLineNumber (int lineNumber) {
        this.lineNumber = lineNumber;
    }

    public boolean needsResolve () {
        return target != null || callee != null;
    }


    // set the branch offset, relative in words
    public void resolveBranch (int targetLine) {
        c = targetLine - lineNumber;
        target = null;
    }

    // set the callee location, absolute in bytes
    public void resolveCall (int targetLine) {
        c = targetLine * 4;
        callee = null;
    }

    public int getByteCode () {
        if (needsResolve()) {
            throw new IllegalStateException("unresolved target: " + this);
        }
        int opc = op.opcode();
        return switch (op) {
            case WRL                     -> DLX.assemble(opc);
            case BSR, RET, JSR           -> DLX.assemble(opc, c);
            case RDI, RDF, RDB           -> DLX.assemble(opc, a);
            case WRI, WRF, WRB           -> DLX.assemble(opc, b);
            case BEQ, BNE, BLT,
                 BGE, BLE, BGT,
                 CHK, CHKI               -> DLX.assemble(opc, a, c);
            case FADDI, FSUBI, FMULI,
                 FDIVI, FMODI, FCMPI     -> DLX.assemble(opc, a, b, fc);
            default                      -> DLX.assemble(opc, a, b, c);
        };
    }

    @Override
    public String toString () {
        String cText = target != null ? "BB" + target.num()
                     : callee != null ? callee.name()
                     : String.valueOf(c);
        String text = switch (op) {
            case WRL                     -> "WRL";
            case BSR, RET, JSR           -> op + " " + cText;
            case RDI, RDF, RDB           -> op + " R" + a;
            case WRI, WRF, WRB           -> op + " R" + b;
            case BEQ, BNE, BLT,
                 BGE, BLE, BGT,
                 CHK, CHKI               -> op + " R" + a + " " + cText;
            case FADDI, FSUBI, FMULI,
                 FDIVI, FMODI, FCMPI     -> op + " R" + a + " R" + b + " " + fc;
            case ADDI, SUBI, MULI, DIVI,
                 MODI, POWI, CMPI, ORI,
                 ANDI, BICI, XORI, LSHI,
                 ASHI, LDW, POP, STW, PSH -> op + " R" + a + " R" + b + " " + c;
            default                      -> op + " R" + a + " R" + b + " R" + c;
        };
        return lineNumber + ": " + text;
    }
}
