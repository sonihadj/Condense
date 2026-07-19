package condense.patterns;

import java.util.HashSet;
import java.util.Map;

public class HyperbolicPattern extends Pattern {

    private final Map<Long, Integer> nodeDegrees;
    private final double exponent;
    private final int edgeCount;

    public HyperbolicPattern(Map<Long, Integer> nodeDegrees,
                             double exponent,
                             int edgeCount) {
        this.type = PatternType.HYPERBOLIC;
        this.nodeDegrees = nodeDegrees;
        this.exponent = exponent;
        this.edgeCount = edgeCount;
        this.nodeIds = new HashSet<>(nodeDegrees.keySet());
    }

    public Map<Long, Integer> getNodeDegrees() {
        return nodeDegrees;
    }

    public double getExponent() {
        return exponent;
    }

    @Override
    public int numberOfEdges() {
        return edgeCount;
    }

    @Override
    public int numberOfMissingEdges(GraphAccessor g) {
        // Placeholder until a more precise MDL for hyperbolic structures is added.
        return 0;
    }
}
