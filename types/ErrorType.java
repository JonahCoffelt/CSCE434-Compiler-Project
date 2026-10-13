package types;

public class ErrorType extends Type {

    private final String message;

    public ErrorType(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }

    @Override
    public String toString() {
        return "error";
    }

    @Override
    public Type assign (Type source) {
        if (source instanceof IntType) {
            return new ErrorType("Cannot assign int to ErrorType(" + message() + ").");
        }
        return new ErrorType("Cannot assign " + source + " to ErrorType(" + message() + ").");
    }
}
