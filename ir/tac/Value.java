package ir.tac;

import types.Type;

public interface Value extends Visitable {

    // type of the value, e.g. to pick the type of a temp that holds a result
    public Type type ();
}
