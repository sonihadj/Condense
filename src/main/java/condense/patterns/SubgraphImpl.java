package condense.patterns;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Simple in-memory subgraph view backed by a GraphAccessor.
 * All degrees/neighbors are restricted to the node set.
 */
public class SubgraphImpl implements Subgraph {

    private final Set<Long> nodeIds;
    private final GraphAccessor graph;
    private final Map<Long, Set<Long>> neighborCache;

    public SubgraphImpl(Set<Long> nodeIds, GraphAccessor graph) {
        this.nodeIds = new HashSet<>(nodeIds);
        this.graph = graph;
        this.neighborCache = new HashMap<>();
    }

    @Override
    public Set<Long> getNodeIds() {
        return Collections.unmodifiableSet(nodeIds);
    }

    @Override
    public int getDegree(long nodeId) {
        return getNeighbors(nodeId).size();
    }

    @Override
    public Set<Long> getNeighbors(long nodeId) {
        Set<Long> cached = neighborCache.get(nodeId);
        if (cached != null) {
            return cached;
        }
        Set<Long> neighbors = new HashSet<>(graph.getNeighbors(nodeId));
        neighbors.retainAll(nodeIds);
        Set<Long> view = Collections.unmodifiableSet(neighbors);
        neighborCache.put(nodeId, view);
        return view;
    }

    @Override
    public Map<Long, Integer> getDegrees() {
        Map<Long, Integer> degrees = new HashMap<>();
        for (Long n : nodeIds) {
            degrees.put(n, getDegree(n));
        }
        return degrees;
    }

    @Override
    public int getEdgeCount() {
        long sum = 0;
        for (Long n : nodeIds) {
            sum += getDegree(n);
        }
        return (int) (sum / 2);
    }

    @Override
    public List<Long> approximateLongestPath() {
        if (nodeIds.isEmpty()) {
            return Collections.emptyList();
        }
        Long start = nodeIds.iterator().next();
        Long farA = bfsFarthest(start).node;
        BfsResult farB = bfsFarthest(farA);
        return buildPath(farB.parent, farA, farB.node);
    }

    @Override
    public double estimateExponent() {
        Map<Long, Integer> degrees = getDegrees();
        List<Integer> sorted = new ArrayList<>(degrees.values());
        sorted.removeIf(d -> d <= 0);
        if (sorted.size() < 2) {
            return 0.0;
        }
        sorted.sort(Collections.reverseOrder());

        // Linear regression on log(rank) vs log(degree)
        double sumX = 0.0;
        double sumY = 0.0;
        double sumXY = 0.0;
        double sumXX = 0.0;
        int n = sorted.size();
        for (int i = 0; i < n; i++) {
            int degree = sorted.get(i);
            double x = Math.log(i + 1);
            double y = Math.log(degree);
            sumX += x;
            sumY += y;
            sumXY += x * y;
            sumXX += x * x;
        }
        double denom = (n * sumXX) - (sumX * sumX);
        if (denom == 0.0) {
            return 0.0;
        }
        double slope = ((n * sumXY) - (sumX * sumY)) / denom;
        return -slope;
    }

    private BfsResult bfsFarthest(Long source) {
        Deque<Long> queue = new ArrayDeque<>();
        Map<Long, Long> parent = new HashMap<>();
        Map<Long, Integer> dist = new HashMap<>();

        queue.add(source);
        dist.put(source, 0);
        parent.put(source, null);

        Long farthest = source;
        int farthestDist = 0;

        while (!queue.isEmpty()) {
            Long u = queue.poll();
            int d = dist.get(u);
            if (d > farthestDist) {
                farthestDist = d;
                farthest = u;
            }
            for (Long v : getNeighbors(u)) {
                if (!dist.containsKey(v)) {
                    dist.put(v, d + 1);
                    parent.put(v, u);
                    queue.add(v);
                }
            }
        }

        return new BfsResult(farthest, parent);
    }

    private List<Long> buildPath(Map<Long, Long> parent, Long start, Long end) {
        List<Long> path = new ArrayList<>();
        Long cur = end;
        while (cur != null) {
            path.add(cur);
            if (cur.equals(start)) {
                break;
            }
            cur = parent.get(cur);
        }
        Collections.reverse(path);
        return path;
    }

    private static class BfsResult {
        private final Long node;
        private final Map<Long, Long> parent;

        private BfsResult(Long node, Map<Long, Long> parent) {
            this.node = node;
            this.parent = parent;
        }
    }
}
