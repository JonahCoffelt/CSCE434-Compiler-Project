package robusta;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import types.*;

public class SymbolTable {

    // we use array list for function overloading
    private final ArrayList<HashMap<String, ArrayList<Symbol>>> tables;

    public SymbolTable () {
        tables = new ArrayList<>();
        enter();
        initPredefinedFunctions();
    }

    private void initPredefinedFunctions () {
        insert(Token.PRE_DEF_IDENT("readInt"), new FuncType(new TypeList(), new IntType()));
        insert(Token.PRE_DEF_IDENT("readFloat"), new FuncType(new TypeList(), new FloatType()));
        insert(Token.PRE_DEF_IDENT("readBool"), new FuncType(new TypeList(), new BoolType()));

        TypeList printIntArgs = new TypeList();
        printIntArgs.append(new IntType());
        insert(Token.PRE_DEF_IDENT("printInt"), new FuncType(printIntArgs, new VoidType()));

        TypeList printFloatArgs = new TypeList();
        printFloatArgs.append(new FloatType());
        insert(Token.PRE_DEF_IDENT("printFloat"), new FuncType(printFloatArgs, new VoidType()));

        TypeList printBoolArgs = new TypeList();
        printBoolArgs.append(new BoolType());
        insert(Token.PRE_DEF_IDENT("printBool"), new FuncType(printBoolArgs, new VoidType()));

        insert(Token.PRE_DEF_IDENT("println"), new FuncType(new TypeList(), new VoidType()));

        for (Type base : List.of(new IntType(), new FloatType(), new BoolType())) {
            TypeList arrcpyArgs = new TypeList();
            arrcpyArgs.append(new ArrayType(base, null));
            arrcpyArgs.append(new ArrayType(base, null));
            arrcpyArgs.append(new IntType());
            insert(Token.PRE_DEF_IDENT("arrcpy"), new FuncType(arrcpyArgs, new VoidType()));
        }
    }

    public void enter () {
        tables.add(new HashMap<>());
    }

    public void exit () {
        if (tables.size() <= 1) {
            throw new Error("Attempted to exit the global scope.");
        }
        tables.remove(tables.size() - 1);
    }

    // lookup name in SymbolTable
    public Symbol lookup (String name) throws SymbolNotFoundError {
        
        // Find the table containing the table 
        int tableIndex = tables.size() - 1;
        while (tableIndex >= 0) {
            ArrayList<Symbol> symbols = tables.get(tableIndex).get(name);
            if (symbols != null && !symbols.isEmpty()) {
                return symbols.get(0); // NOTE only return first for now, we may need to expand for overloaded functions
            }
            tableIndex--;
        }
        throw new SymbolNotFoundError(name);
    }

    // All symbols for name in the innermost scope that defines it (for overload resolution).
    public List<Symbol> lookupAll (String name) {
        int tableIndex = tables.size() - 1;
        while (tableIndex >= 0) {
            ArrayList<Symbol> symbols = tables.get(tableIndex).get(name);
            if (symbols != null && !symbols.isEmpty()) {
                return new ArrayList<>(symbols);
            }
            tableIndex--;
        }
        return Collections.emptyList();
    }

    // insert name in SymbolTable
    public Symbol insert (Token token, Type type) throws RedeclarationError {
        HashMap<String, ArrayList<Symbol>> table = tables.get(tables.size() - 1);
        ArrayList<Symbol> existing = table.get(token.lexeme());

        if (existing == null) {
            ArrayList<Symbol> list = new ArrayList<>();
            Symbol sym = new Symbol(token, type);
            list.add(sym);
            table.put(token.lexeme(), list);
            return sym;
        }

        // functions may be overloaded, and may share a name with a variable
        if (type instanceof FuncType newFunc) {
            for (Symbol s : existing) {
                if (s.type() instanceof FuncType oldFunc && newFunc.signatureEquivalent(oldFunc)) {
                    throw new RedeclarationError(token.lexeme());
                }
            }
            Symbol sym = new Symbol(token, type);
            existing.add(sym);
            return sym;
        }

        // cannot redefine variables
        throw new RedeclarationError(token.lexeme());
    }
}

class SymbolNotFoundError extends Error {

    private static final long serialVersionUID = 1L;
    private final String name;

    public SymbolNotFoundError (String name) {
        super("Symbol " + name + " not found.");
        this.name = name;
    }

    public String name () {
        return name;
    }
}

class RedeclarationError extends Error {

    private static final long serialVersionUID = 1L;
    private final String name;

    public RedeclarationError (String name) {
        super("Symbol " + name + " being redeclared.");
        this.name = name;
    }

    public String name () {
        return name;
    }
}