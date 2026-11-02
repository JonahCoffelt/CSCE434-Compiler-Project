package ir.cfg;

import ir.tac.TAC;
import java.util.StringJoiner;

// To print basic block in Dot language
public class CFGPrinter implements CFGVisitor {

    private final StringBuilder sb = new StringBuilder();

    @Override
    public void visit(BasicBlock block) {
        if (block.visited()) {
            return;
        }
        block.markVisited();

        // node
        StringJoiner body = new StringJoiner("|", "{", "}");
        for (TAC tac : block.instructions()) {
            if (!tac.isEliminated()) {
                body.add(escape(tac.toString()));
            }
        }

        sb.append("  bb").append(block.num())
          .append(" [shape=record, label=\"<b>B").append(block.num())
          .append("|").append(body).append("\"];\n");

        // edges
        for (BasicBlock succ : block.successors()) {
            String kind = succ == block.branchTarget() ? "branch" : "fall-through";
            sb.append("  bb").append(block.num()).append(":s -> bb").append(succ.num())
              .append(":n [label=\"").append(kind).append("\"];\n");
            succ.accept(this);
        }
    }

    // characters that break Dot record labels
    private static String escape(String s) {
        return s.replaceAll("([{}|<>\"\\\\])", "\\\\$1");
    }


    public String result() {
        return sb.toString();
    }
}
