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

        if (baseType instanceof ArrayType baseArray) {
            return that.baseType instanceof ArrayType thatBase && baseArray.equivalent(thatBase);
        }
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

    @Override
    public Type deref() {
        return this;
    }

    // statements
    @Override
    public Type assign(Type source) {
        if (source instanceof ArrayType sourceArray && equivalent(sourceArray)) {
            return this;
        }
        return super.assign(source);
    }
}
