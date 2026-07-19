package condense.patterns;

import java.util.Set;

public class CliquePattern extends Pattern {

    public CliquePattern(Set<Long> nodeIds) {
        this.type = PatternType.CLIQUE;
        this.nodeIds = new java.util.HashSet<>(nodeIds);
    }

    @Override
    public int numberOfEdges() {
        int n = nodeIds.size();
        return n * (n - 1) / 2;
    }

    @Override
    public int numberOfMissingEdges(GraphAccessor g) {
        int missing = 0;
        Long[] nodes = nodeIds.toArray(new Long[0]);
        for (int i = 0; i < nodes.length; i++) {
            for (int j = i + 1; j < nodes.length; j++) {
                if (!g.hasEdge(nodes[i], nodes[j])) {
                    missing++;
                }
            }
        }
        return missing;
    }
}
