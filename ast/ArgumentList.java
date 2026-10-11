package ast;

import java.util.ArrayList;
import java.util.Iterator;

public class ArgumentList extends Node implements Iterable<Expression> {
    private final ArrayList<Expression> arguments;

    public ArgumentList(int lineNum, int charPos) {
        super(lineNum, charPos);
        this.arguments = new ArrayList<>();
    }

    public ArgumentList(int lineNum, int charPos, ArrayList<Expression> arguments) {
        super(lineNum, charPos);
        this.arguments = arguments;
    }

    @Override
    public Iterator<Expression> iterator() {
        return arguments.iterator();
    }

    public void addArgument(Expression argument) {
        arguments.add(argument);
    }

    public boolean empty() {
        return arguments.isEmpty();
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
