package types;

public class BoolType extends Type {

    //boolean
    @Override
    public Type and (Type that) {
        if (that instanceof BoolType) {
            return new BoolType();
        }
        return new ErrorType("Cannot compute " + this + " and " + that + ".");
    }

    @Override
    public Type or (Type that) {
        if (that instanceof BoolType) {
            return new BoolType();
        }
        return new ErrorType("Cannot compute " + this + " or " + that + ".");
    }

    @Override
    public Type not () {
        return new BoolType();
    }

    // designator
    @Override
    public Type deref () {
        return new BoolType();
    }

    // statements
    @Override
    public Type assign (Type source) {
        if (source instanceof BoolType) {
            return new BoolType();
        }
        return new ErrorType("Cannot assign " + source + " to bool.");
    }

    // printing
    @Override
    public String toString() {
        return "bool";
    }
}