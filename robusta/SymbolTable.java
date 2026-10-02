package robusta;

import java.util.HashMap;
import java.util.ArrayList;

public class SymbolTable {

    private ArrayList<HashMap<String, Symbol>> tables;

    public SymbolTable () {
        tables = new ArrayList<HashMap<String, Symbol>>();

        // Enter the global scope
        enter();

        // Add predefined functions
        insert("readInt");
        insert("readFloat");
        insert("readBool");
        insert("printInt");
        insert("printFloat");
        insert("printBool");
        insert("println");
    }

    public void enter() {
        tables.add(new HashMap<String, Symbol>());
    }

    public void exit() {
        // Check if there is a scope to exit
        if (tables.size() == 0) {
            throw new Error("Attempted to exit the global scope.");
        }

        // Remove the current scope
        tables.remove(tables.size() - 1);
    }

    // lookup name in SymbolTable
    public Symbol lookup (String name) throws SymbolNotFoundError {
        
        // Find the table containing the table 
        int tableIndex = tables.size() - 1;
        while (tableIndex >= 0 && !tables.get(tableIndex).containsKey(name)) {
            tableIndex--;
        }

        // Check SymbolNotFoundError error
        if (tableIndex < 0) {
            throw new SymbolNotFoundError(name);
        }

        // Return the symbol from correct table
        HashMap<String, Symbol> table = tables.get(tableIndex);
        return table.get(name);
    }

    // insert name in SymbolTable
    public Symbol insert (String name) throws RedeclarationError {
       
        // Get the current table
        HashMap<String, Symbol> table = tables.get(tables.size() - 1);
       
        // Check RedeclarationError error
        if (table.containsKey(name)) {
            throw new RedeclarationError(name);
        }

        // Add the name and return symbol
        table.put(name, new Symbol(name));
        return table.get(name);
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