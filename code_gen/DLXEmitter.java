package code_gen;

import code_gen.instructions.DLXInstruction;
import code_gen.instructions.Op;
import ir.cfg.BasicBlock;
import ir.cfg.CFG;
import ir.cfg.CFGForest;
import ir.tac.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import ra.Allocations;
import robusta.Symbol;
import types.ArrayType;
import types.Type;

public class DLXEmitter {
    public static final int RETURN_VALUE_REG = 27;
    private static final int GLOBALS_REG = 30;
    private static final int FP_REG = 28;
    private static final int SP_REG = 29;
    public static final int RETURN_ADDRESS_REG = 31; // set by JSR

    // register allocation of every function, from Compiler.regAlloc
    private final java.util.Map<CFG, Allocations> allocations;

    private final List<DLXInstruction> program = new ArrayList<>();

    // where each function / block starts (line = index into program)
    private final HashMap<Symbol, Integer> functionStarts = new HashMap<>();
    private final HashMap<BasicBlock, Integer> blockStarts = new HashMap<>();

    // register allocation of the function being emitted
    private Allocations allocs;

    // offset of each global from R30 (globals live at negative offsets)
    private CFG currentCFG;
    private final HashMap<Symbol, Integer> globalOffsets = new HashMap<>();
    private int globalsSize = 0;
    private final HashMap<Symbol, Integer> localOffsets = new HashMap<>();
    private int frameSize;

    public DLXEmitter (java.util.Map<CFG, Allocations> allocations) {
        this.allocations = allocations;
    }

    // expects the IR to already be out of SSA
    public List<DLXInstruction> emit (CFGForest forest) {
        int offset = 0;
        for (Symbol global : forest.globals()) {
            int size = slotSize(global.type());
            offset -= size;
            globalsSize += size;
            globalOffsets.put(global, offset);
        }

        // main first: execution starts at address 0
        emitFunction(forest.main());
        for (CFG cfg : forest) {
            if (cfg != forest.main()) {
                emitFunction(cfg);
            }
        }

        for (DLXInstruction instr : program) {
            if (instr.target() != null) {
                instr.resolveBranch(blockStarts.get(instr.target()));   // relative, in words
            } else if (instr.callee() != null) {
                instr.resolveCall(functionStarts.get(instr.callee()));  // absolute, in bytes
            }
        }

        return program;
    }

    /* stack - top
     * R30 ----------------- main
     * globals
     * main spills and local arrays
     * ----------------- caller push
     * args
     * FP ----------------- caller prologue
     * caller fp
     * callee saved registers including R31
     * spills and local arrays
     * SP -----------------
     */

    private void emitFunction (CFG cfg) {
        currentCFG = cfg;

        // registers were already allocated by Compiler.regAlloc
        allocs = allocations.get(cfg);
        layoutFrame(cfg);

        functionStarts.put(cfg.function(), program.size());

        // prologue
        if (cfg.isMain()) {
            append(DLXInstruction.binaryOp(Op.SUBI, FP_REG, GLOBALS_REG, globalsSize)); // FP sits below the globals
            append(DLXInstruction.binaryOp(Op.SUBI, SP_REG, FP_REG, frameSize));
        } else {
            append(DLXInstruction.push(FP_REG, SP_REG, -4)); // save caller FP
            append(DLXInstruction.binaryOp(Op.ADD, FP_REG, SP_REG, 0)); // point FP back
            append(DLXInstruction.binaryOp(Op.SUBI, SP_REG, SP_REG, frameSize));
        }

        // blocks are emitted in this order, with the epilogue last so the body doesn't jump around it
        List<BasicBlock> order = new ArrayList<>(cfg.blocks());
        if (cfg.exit() != null && order.remove(cfg.exit())) {
            order.add(cfg.exit());
        }

        for (int i = 0; i < order.size(); i++) {
            BasicBlock block = order.get(i);
            BasicBlock next = i + 1 < order.size() ? order.get(i + 1) : null;
            blockStarts.put(block, program.size());

            TAC last = block.lastInstruction();
            for (TAC tac : block.instructions()) {
                if (tac.isEliminated()) continue;

                // a jump to the block emitted right after this one is not needed
                if (tac == last && tac instanceof Bra bra && bra.target() == next) continue;

                emit(tac);
            }

            // a block without an unconditional jump continues into its fall-through
            BasicBlock fall = block.fallThrough();
            if (fall != null && fall != next) {
                append(DLXInstruction.jump(fall));
            }
        }
    }

    // translate one TAC into DLX instructions
    private void emit (TAC tac) {
        if (tac instanceof Add a) {
            emitBinaryOp(a, Op.ADD);
        } else if (tac instanceof Sub s) {
            emitBinaryOp(s, Op.SUB);
        } else if (tac instanceof Mul m) {
            emitBinaryOp(m, Op.MUL);
        } else if (tac instanceof Div d) {
            emitBinaryOp(d, Op.DIV);
        } else if (tac instanceof Mod m) {
            emitBinaryOp(m, Op.MOD);
        } else if (tac instanceof Pow p) {
            emitBinaryOp(p, Op.POW);
        } else if (tac instanceof And a) {
            emitBinaryOp(a, Op.AND);
        } else if (tac instanceof Or o) {
            emitBinaryOp(o, Op.OR);
        } else if (tac instanceof Cmp c) {
            emitBinaryOp(c, Op.CMP);
        } else if (tac instanceof Adda a) {
            emitBinaryOp(a, Op.ADD);
        } else if (tac instanceof Read r) {
            emitReadOp(r, Op.RDI);
        } else if (tac instanceof ReadF r) {
            emitReadOp(r, Op.RDF);
        } else if (tac instanceof ReadB r) {
            emitReadOp(r, Op.RDB);
        } else if (tac instanceof Write w) {
            emitWriteOp(w, Op.WRI);
        } else if (tac instanceof WriteF w) {
            emitWriteOp(w, Op.WRF);
        } else if (tac instanceof WriteB w) {
            emitWriteOp(w, Op.WRB);
        } else if (tac instanceof WriteNL) {
            append(DLXInstruction.writeNL());
        } else if (tac instanceof Call c) {
            emitCall(c);
        } else if (tac instanceof Return r) {
            emitReturn(r);
        } else if (tac instanceof Move m) {
            emitMove(m);
        } else if (tac instanceof Not n) {
            emitNot(n);
        } else if (tac instanceof Load l) {
            emitLoad(l);
        } else if (tac instanceof Lea l) {
            emitLea(l);
        } else if (tac instanceof Store s) {
            emitStore(s);
        } else if (tac instanceof Push p) {
            append(DLXInstruction.push(reg(p.value()), SP_REG, -4));
        } else if (tac instanceof Arrcpy a) {
            emitArrcpy(a);
        } else if (tac instanceof End) {
            emitEnd();
        } else if (tac instanceof Branch b) {
            append(DLXInstruction.branch(conditionToOp(b.cond()), reg(b.value()), b.target()));
        } else if (tac instanceof Bra b) {
            append(DLXInstruction.jump(b.target()));
        } else {
            throw new UnsupportedOperationException("[DLX EMIT ERROR] No DLX for: " + tac);
        }
    }

    private void emitBinaryOp(BinaryOp binaryOpTac, Op op) {
        // Determine if int or float op (from the operand: cmp's dest is int even for floats)
        boolean isFloat = binaryOpTac.left().type() instanceof types.FloatType;
        Op regOp = isFloat ? toFloatOp(op) : op;

        // Get values from tac
        int dest = reg(binaryOpTac.dest());
        Value left = binaryOpTac.left();
        Value right = binaryOpTac.right();

        // Put commutative literals on right
        if (isCommutative(regOp) && left instanceof Literal) {
            Value tmp = left;
            left = right;
            right = tmp;
        }

        // Check
        if ((left instanceof Literal)) {
            throw new IllegalStateException("[DLX EMIT ERROR] Attempted to emit illegal (literal) op (...).");
        }

        // Determine layout
        if (right instanceof Literal r) {
            appendOpImmediate(regOp, isFloat, dest, reg(left), r);
        }
        else {
            append(DLXInstruction.binaryOp(regOp, dest, reg(left), reg(right)));
        }
    }

    private void emitReadOp(TAC readOpTac, Op op) {
        int dest = reg(readOpTac.dest());
        append(DLXInstruction.read(op, dest));
    }

    private void emitWriteOp(Output writeOpTac, Op op) {
        int source = reg(writeOpTac.value());
        append(DLXInstruction.write(op, source));
    }

    private void emitCall(Call callTac) {
        // args are pushed by TAC beforehand

        append(DLXInstruction.call(callTac.function()));

        // pop args
        int n = callTac.argCount();
        if (n > 0) {
            append(DLXInstruction.binaryOp(Op.ADDI, SP_REG, SP_REG, 4 * n));
        }

        // a dead result may have no register
        Variable dest = callTac.dest();
        if (dest != null && allocs.registers.containsKey(dest)) {
            append(DLXInstruction.move(reg(dest), RETURN_VALUE_REG));
        }
    }

    private void emitReturn(Return returnTac) {
        // copy the return value (if any) into the return-value register: ADD R27, Rv, R0
        Value value = returnTac.value();
        if (value instanceof Literal lit) {
            boolean isFloat = lit.type() instanceof types.FloatType;
            appendOpImmediate(isFloat ? Op.FADD : Op.ADD, isFloat, RETURN_VALUE_REG, 0, lit);
        } else if (value != null) {
            // RA usually pins the value into R27 already so skip the self move
            int source = reg(value);
            if (source != RETURN_VALUE_REG) {
                append(DLXInstruction.binaryOp(Op.ADD, RETURN_VALUE_REG, source, 0));
            }
        }

        // epilogue
        append(DLXInstruction.binaryOp(Op.ADD, SP_REG, FP_REG, 0)); // remove locals
        append(DLXInstruction.pop(FP_REG, SP_REG, 4)); // restore FP to last call

        // jump back to the caller (return address is in R31)
        append(DLXInstruction.ret(RETURN_ADDRESS_REG));
    }

    private void emitEnd() {
        append(DLXInstruction.ret(0));
    }

    // dest = not operand: bools are 0/1, so flip the low bit (XORI d, s, 1)
    // literal operands are lowered to a temp before this
    private void emitNot (Not notTac) {
        append(DLXInstruction.binaryOp(Op.XORI, reg(notTac.dest()), reg(notTac.operand()), 1));
    }

    // dest = load address
    private void emitLoad (Load loadTac) {
        int dest = reg(loadTac.dest());
        Value address = loadTac.operand();

        if (address instanceof GlobalAddress g) {
            append(DLXInstruction.binaryOp(Op.LDW, dest, GLOBALS_REG, globalOffset(g)));
        } else if (address instanceof Variable) {
            append(DLXInstruction.binaryOp(Op.LDW, dest, reg(address), 0));
        } else if (address instanceof LocalAddress l) {
            append(DLXInstruction.binaryOp(Op.LDW, dest, FP_REG, localOffset(l)));
        } else if (address instanceof ParamAddress p) {
            int n = currentCFG.params().size();
            append(DLXInstruction.binaryOp(Op.LDW, dest, FP_REG, 4 * (n - p.index())));
        } else {
            throw new UnsupportedOperationException("[DLX EMIT ERROR] Load from " + address);
        }
    }

    private void emitLea (Lea leaTac) {
        int dest = reg(leaTac.dest());
        Value address = leaTac.operand();
        if (address instanceof LocalAddress l) {
            append(DLXInstruction.binaryOp(Op.ADDI, dest, FP_REG, localOffset(l)));
        } else if (address instanceof GlobalAddress g) {
            append(DLXInstruction.binaryOp(Op.ADDI, dest, GLOBALS_REG, globalOffset(g)));
        } else {
            throw new UnsupportedOperationException("[DLX EMIT ERROR] Lea of " + address);
        }
    }

    // store value address
    private void emitStore (Store storeTac) {
        int value = reg(storeTac.value());
        Value address = storeTac.address();

        if (address instanceof GlobalAddress g) {
            append(DLXInstruction.binaryOp(Op.STW, value, GLOBALS_REG, globalOffset(g)));
        } else if (address instanceof Variable) {
            append(DLXInstruction.binaryOp(Op.STW, value, reg(address), 0));
        } else if (address instanceof LocalAddress l) {
            append(DLXInstruction.binaryOp(Op.STW, value, FP_REG, localOffset(l)));
        } else {
            throw new UnsupportedOperationException("[DLX EMIT ERROR] Store to " + address);
        }
    }

    private int globalOffset (GlobalAddress g) {
        Integer offset = globalOffsets.get(g.symbol());
        if (offset == null) {
            throw new IllegalStateException("[DLX EMIT ERROR] No offset for global " + g);
        }
        return offset;
    }

    private int localOffset (LocalAddress l) {
        Integer offset = localOffsets.get(l.symbol());
        if (offset == null) {
            throw new IllegalStateException("[DLX EMIT ERROR] No offset for local " + l);
        }
        return offset;
    }

    // dest = operand
    private void emitMove (Move moveTac) {
        int dest = reg(moveTac.dest());
        Value src = moveTac.operand();

        // literal: ADDI / fADDI dest, R0, lit
        if (src instanceof Literal lit) {
            boolean isFloat = lit.type() instanceof types.FloatType;
            appendOpImmediate(isFloat ? Op.FADD : Op.ADD, isFloat, dest, 0, lit);
            return;
        }

        // silly move: same register, nothing to do
        int source = reg(src);
        if (source == dest) {
            return;
        }

        append(DLXInstruction.move(dest, source));
    }

    // dest = src op literal (op is the register form; converted to the immediate form here)
    private void appendOpImmediate (Op op, boolean isFloat, int dest, int src, Literal lit) {
        op = toImmediateOp(op);
        if (isFloat) {
            append(DLXInstruction.floatOp(op, dest, src, Float.parseFloat(lit.toString())));
        } else {
            append(DLXInstruction.binaryOp(op, dest, src, intValue(lit)));
        }
    }

    // steal R27 for size so we can still color with 2 registers
    private void emitArrcpy (Arrcpy arrcpyTac) {
        Value count = arrcpyTac.count();
        if (count instanceof Literal lit) {
            append(DLXInstruction.binaryOp(Op.ADDI, RETURN_VALUE_REG, 0, intValue(lit)));
        } else if (count instanceof LocalAddress l) {
            append(DLXInstruction.binaryOp(Op.LDW, RETURN_VALUE_REG, FP_REG, localOffset(l)));
        } else {
            throw new IllegalStateException("[DLX EMIT ERROR] Arrcpy count was not lowered: " + count);
        }
        append(DLXInstruction.binaryOp(Op.ARRCPY, reg(arrcpyTac.destArray()), reg(arrcpyTac.srcArray()), RETURN_VALUE_REG));
    }

    // int / bool literal as an int (true = 1, false = 0)
    private int intValue (Literal lit) {
        return switch (lit.toString()) {
            case "true"  -> 1;
            case "false" -> 0;
            default      -> Integer.parseInt(lit.toString());
        };
    }

    // physical register holding v
    private int reg (Value v) {
        if (!(v instanceof Variable var)) {
            throw new IllegalStateException("[DLX EMIT ERROR] No register for non-variable: " + v);
        }
        Integer color = allocs.registers.get(var);
        if (color == null) {
            throw new IllegalStateException("[DLX EMIT ERROR] Variable was not allocated: " + var);
        }
        return color + 1;
    }

    private boolean isCommutative(Op op) {
        return switch (op) {
            case ADD, MUL, AND, OR, XOR, FADD, FMUL -> true;
            default -> false;
        };
    }

    private Op toFloatOp(Op op) {
        return switch (op) {
            case ADD  -> Op.FADD;
            case SUB  -> Op.FSUB;
            case MUL  -> Op.FMUL;
            case DIV  -> Op.FDIV;
            case MOD  -> Op.FMOD;
            case CMP  -> Op.FCMP;
            case ADDI -> Op.FADDI;
            case SUBI -> Op.FSUBI;
            case MULI -> Op.FMULI;
            case DIVI -> Op.FDIVI;
            case MODI -> Op.FMODI;
            case CMPI -> Op.FCMPI;
            default -> throw new IllegalArgumentException("[DLX EMIT ERROR] No float version of " + op);
        };
    }

    private Op toImmediateOp(Op op) {
        return switch (op) {
            case ADD  -> Op.ADDI;
            case SUB  -> Op.SUBI;
            case MUL  -> Op.MULI;
            case DIV  -> Op.DIVI;
            case MOD  -> Op.MODI;
            case POW  -> Op.POWI;
            case CMP  -> Op.CMPI;
            case OR   -> Op.ORI;
            case AND  -> Op.ANDI;
            case BIC  -> Op.BICI;
            case XOR  -> Op.XORI;
            case LSH  -> Op.LSHI;
            case ASH  -> Op.ASHI;
            case CHK  -> Op.CHKI;
            case FADD -> Op.FADDI;
            case FSUB -> Op.FSUBI;
            case FMUL -> Op.FMULI;
            case FDIV -> Op.FDIVI;
            case FMOD -> Op.FMODI;
            case FCMP -> Op.FCMPI;
            default -> throw new IllegalArgumentException("[DLX EMIT ERROR] No immediate version of " + op);
        };
    }

    private Op conditionToOp(Branch.Cond cond) {
        return switch (cond) {
            case EQ -> Op.BEQ;  case NE -> Op.BNE;
            case LT -> Op.BLT;  case LE -> Op.BLE;
            case GT -> Op.BGT;  case GE -> Op.BGE;
        };
    }

    // append an instruction and record its line
    private void append(DLXInstruction instr) {
        instr.setLineNumber(program.size());
        program.add(instr);
    }

    private void layoutFrame(CFG cfg) {
        localOffsets.clear();
        int offset = 0;
        for (BasicBlock block : cfg.blocks()) {
            for (TAC tac : block.instructions()) {
                if (tac.isEliminated()) continue;
                for (Value v : tac.uses()) {
                    // local and not already used
                    if (v instanceof LocalAddress l && !localOffsets.containsKey(l.symbol())) {
                        offset -= slotSize(l.symbol().type());
                        localOffsets.put(l.symbol(), offset);
                    }
                }
            }
        }
        // grows down
        frameSize = -offset;
    }

    private int slotSize(Type type) {
        // scalars are 4 long
        if (!(type instanceof ArrayType)) {
            return 4;
        }

        ArrayType ary = (ArrayType) type;

        return ary.size() * slotSize(ary.baseType());
    }
}

// calls with more registers than args fail