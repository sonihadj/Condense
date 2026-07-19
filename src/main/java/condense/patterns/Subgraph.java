package condense.patterns;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface Subgraph {

    Set<Long> getNodeIds();

    int getDegree(long nodeId);

    Set<Long> getNeighbors(long nodeId);

    Map<Long, Integer> getDegrees();

    int getEdgeCount();

    List<Long> approximateLongestPath();

    double estimateExponent();
}
