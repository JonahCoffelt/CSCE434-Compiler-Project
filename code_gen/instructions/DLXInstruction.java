package code_gen.instructions;

import ir.cfg.BasicBlock;
import robusta.DLX;
import robusta.Symbol;

// One DLX instruction. Create through the static factories below.
// Branches/calls are created with a symbolic target (block/function) and
// resolved to a numeric c in the emitter's second pass.
public class DLXInstruction {

    private final Op op;
    private int a;
    private int b;
    private int c;
    private float fc;            // immediate for fADDI..fCMPI

    private int lineNumber;      // index (in words) of this instruction in the program

    private BasicBlock target;   // unresolved branch target
    private Symbol callee;       // unresolved call target

    private DLXInstruction (Op op, int a, int b, int c) {
        this.op = op;
        this.a = a;
        this.b = b;
        this.c = c;
        this.lineNumber = -1;
    }

    // a = b op c (register and immediate variants, loads/stores, ARRCPY)
    public static DLXInstruction of (Op op, int a, int b, int c) {
        return new DLXInstruction(op, a, b, c);
    }

    // a = b op float c (fADDI..fCMPI)
    public static DLXInstruction floatImm (Op op, int a, int b, float c) {
        DLXInstruction instr = new DLXInstruction(op, a, b, 0);
        instr.fc = c;
        return instr;
    }

    // conditional branch on register reg to a block (BEQ..BGT)
    public static DLXInstruction branch (Op op, int reg, BasicBlock target) {
        DLXInstruction instr = new DLXInstruction(op, reg, 0, 0);
        instr.target = target;
        return instr;
    }

    // unconditional branch: BEQ R0 target
    public static DLXInstruction jump (BasicBlock target) {
        return branch(Op.BEQ, 0, target);
    }

    // JSR to a function
    public static DLXInstruction call (Symbol function) {
        DLXInstruction instr = new DLXInstruction(Op.JSR, 0, 0, 0);
        instr.callee = function;
        return instr;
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

    // CHK / CHKI: halt if reg < 0 or reg >= c
    public static DLXInstruction check (Op op, int reg, int c) {
        return new DLXInstruction(op, reg, 0, c);
    }

    // getters / setters ========================================================

    public Op op () {
        return op;
    }

    public int lineNumber () {
        return lineNumber;
    }

    public void setLineNumber (int lineNumber) {
        this.lineNumber = lineNumber;
    }

    public BasicBlock target () {
        return target;
    }

    public Symbol callee () {
        return callee;
    }

    public boolean needsResolve () {
        return target != null || callee != null;
    }


    // branch offset is relative, in words
    public void resolveBranch (int targetLine) {
        c = targetLine - lineNumber;
        target = null;
    }

    // JSR address is absolute, in bytes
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
