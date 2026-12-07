package ra;

import ir.tac.Variable;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


// edges struct
public class Vertex implements Comparable<Vertex> {
    // fixed iteration order that does not depend on identity hashes
    public static final Comparator<Vertex> BY_HEAD = Comparator.comparing(Vertex::getVariableHead);

    public final Set<Variable> variables = new HashSet<>();
    public final Set<Vertex> interference = new HashSet<>();
    public final Set<Vertex> move = new HashSet<>();
    public int color = -1;

    public Vertex() {}

    public Vertex(Variable v) {
        variables.add(v);
    }

    public int color(int k) {
        boolean[] taken = new boolean[k];

        for (Vertex v : interference) {
            if (v.color >= 0 && v.color < k) {
                taken[v.color] = true;
            }
        }

        for (int c = 0; c < k; c++) {
            if (!taken[c]) {
                color = c;
                return color;
            }
        }

        color = -1;
        return color;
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

    // heuristics
    public Variable getVariableHead() {
        return Collections.max(variables);
    }

    @Override
    public int compareTo(Vertex other) {
        // compare interferences
        int cmp = Integer.compare(degree(), other.degree());
        if (cmp != 0) return cmp;

        // compare heads
        cmp = getVariableHead().compareTo(other.getVariableHead());
        return cmp;
    }
}
