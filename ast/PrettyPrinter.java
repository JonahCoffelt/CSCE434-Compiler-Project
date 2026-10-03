package ast;

// NOTE some of the visit functions may be incorrect
public class PrettyPrinter implements NodeVisitor {

    private int depth = 0;
    private StringBuilder sb = new StringBuilder();

    private void println (Node n, String message) {
        String indent = "";
        for (int i = 0; i < depth; i++) {
            indent += "  ";
        }
        sb.append(indent + n.getClassInfo() + message + "\n");
    }

    @Override
    public String toString () {
        return sb.toString();
    }

    @Override
    public void visit (BoolLiteral node) {
        println(node, "[" + node.value() + "]");
    }

    @Override
    public void visit (IntegerLiteral node) {
        println(node, "[" + node.value() + "]");
    }

    @Override
    public void visit (FloatLiteral node) {
        println(node, "[" + node.value() + "]");
    }

    // @Override
    // public void visit (AddressOf node) {
    //     println(node, "[" + node.symbol() + "]");
    // }

    // @Override
    // public void visit (ArrayIndex node) {
    //     println(node, "[" + node.symbol() + "]");
    // }

    // @Override
    // public void visit (Dereference node) {
    //     println(node, "[" + node.symbol() + "]");
    // }

    @Override
    public void visit (LogicalNot node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (Power node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (Multiplication node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (Division node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (Modulo node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (LogicalAnd node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (Addition node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (Subtraction node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (LogicalOr node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (Relation node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (Assignment node) {
        println(node, "");
        depth++;
        node.lhs().accept(this);
        node.rhs().accept(this);
        depth--;
    }

    @Override
    public void visit (ArgumentList node) {
        println(node, "");
        depth++;
        for (Expression e : node) {
            e.accept(this);
        }
        depth--;
    }

    @Override
    public void visit (StatementSequence node) {
        println(node, "");
        depth++;
        for (Statement s : node) {
            s.accept(this);
        }
        depth--;
    }

    @Override
    public void visit (VariableDeclaration node) {
        println(node, "[" + node.symbol() + "]");
    }

    @Override
    public void visit (FunctionDeclaration node) {
        println(node, "[" + node.symbol() + "]");
        depth++;
        node.body().accept(this);
        depth--;
    }

    @Override
    public void visit (DeclarationList node) {
        if (node.empty()) return;
        println(node, "");
        depth++;
        for (Declaration d : node) {
            d.accept(this);
        }
        depth--;
    }

    @Override
    public void visit (Computation node) {
        println(node, "[" + node.main() + "]");
        depth++;
        node.variables().accept(this);
        node.functions().accept(this);
        node.mainStatementSequence().accept(this);
        depth--;
    }
}