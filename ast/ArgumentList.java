package ast;

import java.util.ArrayList;
import java.util.Iterator;

public class ArgumentList extends Node implements Iterable<Expression> {
    private final ArrayList<Expression> arguments;

    public ArgumentList(int lineNum, int charPos, ArrayList<Expression> arguments) {
        super(lineNum, charPos);
        this.arguments = arguments;
    }

    @Override
    public Iterator<Expression> iterator() {
        return arguments.iterator();
    }

    public boolean empty() {
        return arguments.isEmpty();
    }

    @Override
    public void accept(NodeVisitor visitor) {
        visitor.visit(this);
    }
}
