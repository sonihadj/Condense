package condense.patterns;

/**
 * Simple MDL interface for scoring a pattern on a subgraph.
 * This is a heuristic score, not the full CONDENSE MDL.
 */
public interface MDLComputer {

    /**
     * Compute a cost for a pattern on a given subgraph.
     * Lower is better.
     */
    double computeCost(Pattern pattern, Subgraph subgraph, GraphAccessor graph);
}
