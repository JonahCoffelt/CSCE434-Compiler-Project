package types;

public class ArrayType extends Type {

    private final Type baseType;
    private final Integer size; // NOTE use null for array parameters

    public ArrayType(Type baseType, Integer size) {
        this.baseType = baseType;
        this.size = size;
    }

    public Type baseType() {
        return baseType;
    }

    public Integer size() {
        return size;
    }

    @Override
    public String toString() {
        // type only
        if (size == null) {
            return baseType + "[]";
        }

        // type and size
        return baseType + "[" + size + "]";
    }

    public boolean equivalent(ArrayType that) {
        if (that == null) {
            return false;
        }

        // both sized but unequal
        if (size != null && that.size != null && !size.equals(that.size)) {
            return false;
        }

        // at least one has size
        return baseType.getClass().equals(that.baseType.getClass());
    }

    //designator
    @Override
    public Type index(Type that) {
        if (that instanceof IntType) {
            return baseType;
        }
        return new ErrorType("Cannot index " + this + " with " + that + ".");
    }
}
