package condense.patterns;

import java.util.Set;

public abstract class Pattern {

    protected PatternType type;
    protected Set<Long> nodeIds;

    public PatternType getType() {
        return type;
    }

    public Set<Long> getNodeIds() {
        return nodeIds;
    }

    /** Number of edges in the ideal pattern model (||s||). */
    public abstract int numberOfEdges();

    /**
     * Missing edges relative to the ideal model (||s||_0).
     */
    public abstract int numberOfMissingEdges(GraphAccessor g);
}
