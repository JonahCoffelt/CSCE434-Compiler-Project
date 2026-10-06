package robusta;

import types.Type;

public class Symbol {

    private String name;
    private Type type;

    public Symbol (String name, Type type) {
        this.name = name;
        this.type = type;
    }
    public String name () {
        return name;
    }
    public Type type () {
        return type;
    }


}