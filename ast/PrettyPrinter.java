package ast;

public class PrettyPrinter implements NodeVisitor {

    private final StringBuilder sb = new StringBuilder();

    private void println(Node n, String message) {
        if (sb.length() > 0) {
            sb.append('\n');
        }
        sb.append(nodeName(n)).append(message);
    }

    private String nodeName(Node n) {
        try {
            return ASTNonTerminal.valueOf(n.getClass().getSimpleName()).toString();
        } catch (IllegalArgumentException e) {
            return n.getClassInfo();
        }
    }

    @Override
    public String toString() {
        return sb.toString();
    }

    @Override
    public void visit(BoolLiteral node) {
        println(node, "[" + node.token().lexeme() + "]");
    }

    @Override
    public void visit(IntegerLiteral node) {
        println(node, "[" + node.token().lexeme() + "]");
    }

    @Override
    public void visit(FloatLiteral node) {
        println(node, "[" + node.token().lexeme() + "]");
    }

    @Override
    public void visit(AddressOf node) {
        println(node, "[" + node.symbol() + "]");
    }

    @Override
    public void visit(ArrayIndex node) {
        println(node, "");
        node.base().accept(this);
        node.index().accept(this);
    }

    @Override
    public void visit(Dereference node) {
        println(node, "");
        node.expression().accept(this);
    }

    @Override
    public void visit(LogicalNot node) {
        println(node, "");
        node.expr().accept(this);
    }

    @Override
    public void visit(Power node) {
        println(node, "");
        node.lhs().accept(this);
        node.rhs().accept(this);
    }

    @Override
    public void visit(Multiplication node) {
        println(node, "");
        node.lhs().accept(this);
        node.rhs().accept(this);
    }

    @Override
    public void visit(Division node) {
        println(node, "");
        node.lhs().accept(this);
        node.rhs().accept(this);
    }

    @Override
    public void visit(Modulo node) {
        println(node, "");
        node.lhs().accept(this);
        node.rhs().accept(this);
    }

    @Override
    public void visit(LogicalAnd node) {
        println(node, "");
        node.lhs().accept(this);
        node.rhs().accept(this);
    }

    @Override
    public void visit(Addition node) {
        println(node, "");
        node.lhs().accept(this);
        node.rhs().accept(this);
    }

    @Override
    public void visit(Subtraction node) {
        println(node, "");
        node.lhs().accept(this);
        node.rhs().accept(this);
    }

    @Override
    public void visit(LogicalOr node) {
        println(node, "");
        node.lhs().accept(this);
        node.rhs().accept(this);
    }

    @Override
    public void visit(Relation node) {
        println(node, "[" + node.operator().lexeme() + "]");
        node.lhs().accept(this);
        node.rhs().accept(this);
    }

    @Override
    public void visit(Assignment node) {
        println(node, "");
        node.lhs().accept(this);
        if (node.rhs() != null) {
            node.rhs().accept(this);
        }
    }

    @Override
    public void visit(ArgumentList node) {
        println(node, "");
        for (Expression e : node) {
            e.accept(this);
        }
    }

    @Override
    public void visit(StatementSequence node) {
        println(node, "");
        for (Statement s : node) {
            s.accept(this);
        }
    }

    @Override
    public void visit(VariableDeclaration node) {
        println(node, "[" + node.symbol() + "]");
    }

    @Override
    public void visit(FunctionDeclaration node) {
        println(node, "[" + node.symbol() + "]");
        node.body().accept(this);
    }

    @Override
    public void visit(DeclarationList node) {
        if (node.empty()) {
            return;
        }
        println(node, "");
        for (Declaration d : node) {
            d.accept(this);
        }
    }

    @Override
    public void visit(FunctionBody node) {
        println(node, "");
        node.declarations().accept(this);
        node.statements().accept(this);
    }

    @Override
    public void visit(FunctionCall node) {
        println(node, "[" + node.function() + "]");
        node.arguments().accept(this);
    }

    @Override
    public void visit(IfStatement node) {
        println(node, "");
        node.expression().accept(this);
        node.statementSequence().accept(this);
        if (node.elseStatementSequence() != null) {
            node.elseStatementSequence().accept(this);
        }
    }

    @Override
    public void visit(WhileStatement node) {
        println(node, "");
        node.condition().accept(this);
        node.body().accept(this);
    }

    @Override
    public void visit(RepeatStatement node) {
        println(node, "");
        node.condition().accept(this);
        node.body().accept(this);
    }

    @Override
    public void visit(ReturnStatement node) {
        println(node, "");
        if (node.expression() != null) {
            node.expression().accept(this);
        }
    }

    @Override
    public void visit(Computation node) {
        println(node, "[" + node.main() + "]");
        node.variables().accept(this);
        node.functions().accept(this);
        node.mainStatementSequence().accept(this);
    }
}
