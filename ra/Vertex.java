package ra;

import ir.tac.Variable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


// edges struct
public class Vertex {
    public final Set<Variable> variables = new HashSet<>();
    public final Set<Vertex> interference = new HashSet<>();
    public final Set<Vertex> move = new HashSet<>();

    public Vertex() {}

    public Vertex(Variable v) {
        variables.add(v);
    }

    public int degree() {
        return interference.size();
    }

    public int degreeBut(Set<Vertex> exclude) {
        Set<Vertex> copy = new HashSet<>(interference);
        copy.removeAll(exclude);
        return copy.size();
    }

    // briggs
    public boolean canCoalesce(Vertex other, int k) {
        // vertices that interfere cannot coalesce
        if (this == other || interference.contains(other)) {
            return false;
        }

        Set<Vertex> ab = new HashSet<>(List.of(this, other));

        Set<Vertex> nbd = new HashSet<>(other.interference);
        nbd.addAll(this.interference);

        int badNeighbors = 0;
        for (Vertex neighbor : nbd) {
            int abDegree = neighbor.degree();

            if (neighbor.interference.containsAll(ab)) {
                abDegree--;
            }

            if (abDegree >= k) {
                badNeighbors++;
            }
        }

        return badNeighbors < k;
    }
}
