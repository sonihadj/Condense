package condense.patterns;

import java.util.HashSet;
import java.util.List;

public class ChainPattern extends Pattern {

    private final List<Long> orderedNodes;

    public ChainPattern(List<Long> orderedNodes) {
        this.type = PatternType.CHAIN;
        this.orderedNodes = new java.util.ArrayList<>(orderedNodes);
        this.nodeIds = new HashSet<>(this.orderedNodes);
    }

    public List<Long> getOrderedNodes() {
        return orderedNodes;
    }

    @Override
    public int numberOfEdges() {
        return Math.max(0, orderedNodes.size() - 1);
    }

    @Override
    public int numberOfMissingEdges(GraphAccessor g) {
        int missing = 0;
        for (int i = 0; i < orderedNodes.size() - 1; i++) {
            long u = orderedNodes.get(i);
            long v = orderedNodes.get(i + 1);
            if (!g.hasEdge(u, v)) {
                missing++;
            }
        }
        return missing;
    }
}
