package ra;

import ir.tac.Variable;
import java.util.HashMap;
import java.util.Map;


// struct for mapping allocations
public class Allocations {
    public final Map<Variable, Integer> registers = new HashMap<>();
    public final Map<Variable, Integer> spills = new HashMap<>();
}
