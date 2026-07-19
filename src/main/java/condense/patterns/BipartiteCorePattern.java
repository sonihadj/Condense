package condense.patterns;

import java.util.HashSet;
import java.util.Set;

public class BipartiteCorePattern extends Pattern {

    private final Set<Long> left;
    private final Set<Long> right;

    public BipartiteCorePattern(Set<Long> left, Set<Long> right) {
        this.type = PatternType.BIPARTITE_CORE;
        this.left = new HashSet<>(left);
        this.right = new HashSet<>(right);

        this.nodeIds = new HashSet<>();
        nodeIds.addAll(this.left);
        nodeIds.addAll(this.right);
    }

    public Set<Long> getLeft() {
        return left;
    }

    public Set<Long> getRight() {
        return right;
    }

    @Override
    public int numberOfEdges() {
        return left.size() * right.size();
    }

    @Override
    public int numberOfMissingEdges(GraphAccessor g) {
        int missing = 0;
        for (Long u : left) {
            for (Long v : right) {
                if (!g.hasEdge(u, v)) {
                    missing++;
                }
            }
        }
        return missing;
    }
}
