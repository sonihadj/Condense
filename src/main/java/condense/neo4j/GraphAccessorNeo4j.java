package condense.neo4j;

import condense.patterns.GraphAccessor;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.neo4j.graphdb.Direction;
import org.neo4j.graphdb.Label;
import org.neo4j.graphdb.Node;
import org.neo4j.graphdb.Relationship;
import org.neo4j.graphdb.RelationshipType;
import org.neo4j.graphdb.Transaction;

public class GraphAccessorNeo4j implements GraphAccessor {

    private final Transaction tx;
    private final Label label;
    private final String idProperty;
    private final RelationshipType relType;
    private final Map<Long, Node> nodeById;
    private final int nodeCount;

    public GraphAccessorNeo4j(Transaction tx,
                              String label,
                              String idProperty,
                              String relType,
                              Map<Long, Node> nodeById) {
        this.tx = tx;
        this.label = Label.label(label);
        this.idProperty = idProperty;
        this.relType = (relType == null || relType.isBlank()) ? null : RelationshipType.withName(relType);
        this.nodeById = nodeById;
        this.nodeCount = computeNodeCount();
    }

    @Override
    public boolean hasEdge(long u, long v) {
        Node nu = nodeById.get(u);
        Node nv = nodeById.get(v);
        if (nu == null || nv == null) {
            return false;
        }
        Iterable<Relationship> rels = (relType == null)
                ? nu.getRelationships(Direction.BOTH)
                : nu.getRelationships(Direction.BOTH, relType);
        for (Relationship r : rels) {
            if (r.getOtherNode(nu).equals(nv)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getDegree(long nodeId) {
        return getNeighbors(nodeId).size();
    }

    @Override
    public Set<Long> getNeighbors(long nodeId) {
        Node n = nodeById.get(nodeId);
        if (n == null) {
            return Set.of();
        }
        Set<Long> neighbors = new HashSet<>();
        Iterable<Relationship> rels = (relType == null)
                ? n.getRelationships(Direction.BOTH)
                : n.getRelationships(Direction.BOTH, relType);
        for (Relationship r : rels) {
            Node other = r.getOtherNode(n);
            Long otherId = toLongId(other.getProperty(idProperty, null));
            if (otherId != null) {
                neighbors.add(otherId);
            }
        }
        return neighbors;
    }

    @Override
    public int getNodeCount() {
        return nodeCount;
    }

    private int computeNodeCount() {
        int count = 0;
        try (var nodes = tx.findNodes(label)) {
            while (nodes.hasNext()) {
                nodes.next();
                count++;
            }
        }
        return count;
    }

    private Long toLongId(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
