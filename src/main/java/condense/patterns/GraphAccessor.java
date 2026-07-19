package condense.patterns;

import java.util.Set;

/**
 * Utility interface to query the real graph (Neo4j).
 * Implemented later to connect to Neo4j.
 */
public interface GraphAccessor {

    boolean hasEdge(long u, long v);

    int getDegree(long nodeId);

    Set<Long> getNeighbors(long nodeId);

    /**
     * Optional: total number of nodes in the full graph.
     * Return <= 0 if unknown; local subgraph size will be used instead.
     */
    default int getNodeCount() {
        return -1;
    }
}
