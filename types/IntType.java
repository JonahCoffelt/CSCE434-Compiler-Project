package types;

public class IntType extends Type {

    // arithmetic
    @Override
    public Type mul (Type that) {
        if (that instanceof IntType) {
            return new IntType();
        }
        return new ErrorType("Cannot multiply int with " + that + ".");
    }

    @Override
    public Type div (Type that) {
        if (that instanceof IntType) {
            return new IntType();
        }
        return new ErrorType("Cannot divide int by " + that + ".");
    }

    @Override
    public Type add (Type that) {
        if (that instanceof IntType) {
            return new IntType();
        }
        return new ErrorType("Cannot add int to " + that + ".");
    }

    @Override
    public Type sub (Type that) {
        if (that instanceof IntType) {
            return new IntType();
        }
        return new ErrorType("Cannot subtract " + that + " from int.");
    }

    @Override
    public Type pow (Type that) {
        if (that instanceof IntType) {
            return new IntType();
        }
        return new ErrorType("Cannot raise int to the power of " + that + ".");
    }

    @Override
    public Type mod (Type that) {
        if (that instanceof IntType) {
            return new IntType();
        }
        return new ErrorType("Cannot modulo int by " + that + ".");
    }

    // relational
    @Override
    public Type compare (Type that) {
        if (that instanceof IntType) {
            return new BoolType();
        }
        return new ErrorType("Cannot compare int with " + that + ".");
    }

    // designator
    @Override
    public Type deref () {
        return new IntType();
    }

    // statements
    @Override
    public Type assign (Type source) {
        if (source instanceof IntType) {
            return new IntType();
        }
        if (source instanceof ErrorType errorType) {
            return new ErrorType("Cannot assign int to ErrorType(" + errorType.message() + ").");
        }
        return new ErrorType("Cannot assign " + source + " to int.");
    }

    // printing
    @Override
    public String toString() {
        return "int";
    }
}