package condense.patterns;

import java.util.HashSet;
import java.util.Set;

public class StarPattern extends Pattern {

    private final Long centerId;
    private final Set<Long> spokes;

    public StarPattern(Long centerId, Set<Long> spokes) {
        this.type = PatternType.STAR;
        this.centerId = centerId;
        this.spokes = new HashSet<>(spokes);

        this.nodeIds = new HashSet<>();
        if (centerId != null) {
            nodeIds.add(centerId);
        }
        nodeIds.addAll(this.spokes);
    }

    public Long getCenterId() {
        return centerId;
    }

    public Set<Long> getSpokes() {
        return spokes;
    }

    @Override
    public int numberOfEdges() {
        return spokes.size();
    }

    @Override
    public int numberOfMissingEdges(GraphAccessor g) {
        if (centerId == null) {
            return 0;
        }
        int missing = 0;
        for (Long s : spokes) {
            if (!g.hasEdge(centerId, s)) {
                missing++;
            }
        }
        return missing;
    }
}
