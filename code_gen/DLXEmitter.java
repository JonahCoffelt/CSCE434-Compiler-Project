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
import robusta.Symbol;

public class DLXEmitter {

    private final List<DLXInstruction> program = new ArrayList<>();

    // where each function / block starts (line = index into program)
    private final HashMap<Symbol, Integer> functionStarts = new HashMap<>();
    private final HashMap<BasicBlock, Integer> blockStarts = new HashMap<>();

    public List<DLXInstruction> emit (CFGForest forest) {
        // main first: execution starts at address 0
        emitFunction(forest.main());
        for (CFG cfg : forest) {
            if (cfg != forest.main()) {
                emitFunction(cfg);
            }
        }
        return program;
    }

    private void emitFunction (CFG cfg) {
        functionStarts.put(cfg.function(), program.size());

        for (BasicBlock block : cfg) {
            blockStarts.put(block, program.size());

            for (TAC tac : block.instructions()) {
                if (!tac.isEliminated()) {
                    emit(tac);
                }
            }
        }
    }

    // translate one TAC into DLX instructions
    private void emit (TAC tac) {
        switch (tac) {
            case Add add -> emitAdd(add);
            default -> throw new UnsupportedOperationException("no DLX for: " + tac);
        }
    }

    // dest = left + right
    private void emitAdd (Add add) {
        boolean isFloat = add.dest().type() instanceof types.FloatType;
        Op regOp = isFloat ? Op.FADD : Op.ADD;

        int dest = reg(add.dest());
        Value left = add.left();
        Value right = add.right();

        // add is commutative: put a literal (if any) on the right
        if (left instanceof Literal) {
            Value tmp = left;
            left = right;
            right = tmp;
        }

        if (left instanceof Literal l) {
            // both literals: dest = 0 + l, then dest += r
            addImmediate(isFloat, dest, 0, l);
            addImmediate(isFloat, dest, dest, (Literal) right);
        } else if (right instanceof Literal r) {
            addImmediate(isFloat, dest, reg(left), r);
        } else {
            add(DLXInstruction.of(regOp, dest, reg(left), reg(right)));
        }
    }

    // dest = src + literal (ADDI / fADDI)
    private void addImmediate (boolean isFloat, int dest, int src, Literal lit) {
        if (isFloat) {
            add(DLXInstruction.floatImm(Op.FADDI, dest, src, Float.parseFloat(lit.toString())));
        } else {
            add(DLXInstruction.of(Op.ADDI, dest, src, Integer.parseInt(lit.toString())));
        }
    }

    // register holding a variable
    // TODO: replace with register allocator result (and spill handling)
    private final HashMap<Variable, Integer> registers = new HashMap<>();

    private int reg (Value v) {
        Integer r = registers.get((Variable) v);
        if (r == null) {
            throw new IllegalStateException("no register for " + v);
        }
        return r;
    }

    // append an instruction and record its line
    private void add (DLXInstruction instr) {
        instr.setLineNumber(program.size());
        program.add(instr);
    }
}
