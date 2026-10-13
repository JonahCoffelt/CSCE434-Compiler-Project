package types;

public class FuncType extends Type {

    private final TypeList params;
    private final Type returnType;

    public FuncType(TypeList params, Type returnType) {
        this.params = params;
        this.returnType = returnType;
    }

    public TypeList params() {
        return params;
    }

    public Type returnType() {
        return returnType;
    }

    public boolean signatureEquivalent(FuncType that) {
        if (that == null) {
            return false;
        }
        return params.equivalent(that.params);
    }

    // printing
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("(");
        boolean first = true;
        for (Type p : params) {
            if (!first) {
                sb.append(',');
            }
            sb.append(p);
            first = false;
        }
        sb.append(")->");
        sb.append(returnType);
        return sb.toString();
    }

    // statements
    @Override
    public Type call(Type args) {
        if (args instanceof TypeList argsList && argsList.equivalent(params)) {
            return returnType;
        }
        return new ErrorType("Cannot call " + this + " with " + args + ".");
    }
}
