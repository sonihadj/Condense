package condense.patterns;

import java.util.*;

/**
 * Pattern factory: from a subgraph (Subgraph),
 * builds the 5 representations:
 *  - Clique
 *  - Star
 *  - Bipartite Core
 *  - Chain
 *  - Hyperbolic
 *
 * Then picks the best pattern with an MDLComputer.
 */
public class PatternFactory {

    /**
     * Represent g as a clique (fully connected).
     * We use all nodes from the subgraph.
     */
    public CliquePattern asClique(Subgraph g) {
        return new CliquePattern(g.getNodeIds());
    }

    /**
     * Represent g as a star:
     *  - center = node with max degree in g
     *  - spokes = neighbors of the center
     */
    public StarPattern asStar(Subgraph g) {
        Set<Long> nodes = g.getNodeIds();
        if (nodes.isEmpty()) {
            return new StarPattern(null, Collections.emptySet());
        }

        Long bestCenter = null;
        int bestDegree = -1;

        for (Long node : nodes) {
            int degree = g.getDegree(node);
            if (degree > bestDegree) {
                bestDegree = degree;
                bestCenter = node;
            }
        }

        if (bestCenter == null) {
            return new StarPattern(null, Collections.emptySet());
        }

        Set<Long> neighbors = new HashSet<>(g.getNeighbors(bestCenter));
        // Ensure we stay inside the subgraph.
        neighbors.retainAll(nodes);

        return new StarPattern(bestCenter, neighbors);
    }

    /**
     * Represent g as a bipartite-core (L/R).
     * Simple heuristic:
     *  - L: highest-degree node
     *  - R: its neighbors
     *  - remaining nodes go to L
     */
    public BipartiteCorePattern asBipartiteCore(Subgraph g) {
        Set<Long> nodes = g.getNodeIds();
        if (nodes.size() < 2) {
            return new BipartiteCorePattern(Collections.emptySet(), Collections.emptySet());
        }

        Long seed = null;
        int bestDegree = -1;

        for (Long node : nodes) {
            int degree = g.getDegree(node);
            if (degree > bestDegree) {
                bestDegree = degree;
                seed = node;
            }
        }

        if (seed == null) {
            return new BipartiteCorePattern(Collections.emptySet(), Collections.emptySet());
        }

        Set<Long> left = new HashSet<>();
        Set<Long> right = new HashSet<>();

        left.add(seed);

        Set<Long> neighbors = new HashSet<>(g.getNeighbors(seed));
        neighbors.retainAll(nodes);
        right.addAll(neighbors);

        for (Long node : nodes) {
            if (!left.contains(node) && !right.contains(node)) {
                left.add(node);
            }
        }

        // Degenerate case: if R is empty, do a simple split.
        if (right.isEmpty()) {
            left.clear();
            right.clear();
            int i = 0;
            for (Long node : nodes) {
                if (i % 2 == 0) left.add(node);
                else right.add(node);
                i++;
            }
        }

        return new BipartiteCorePattern(left, right);
    }

    /**
     * Represent g as a chain (path):
     *  - uses approximation provided by Subgraph (approximateLongestPath)
     */
    public ChainPattern asChain(Subgraph g) {
        List<Long> path = g.approximateLongestPath();
        if (path == null || path.isEmpty()) {
            // Fallback: any order.
            path = new ArrayList<>(g.getNodeIds());
        }
        return new ChainPattern(path);
    }

    /**
     * Represent g as a hyperbolic structure:
     *  - degrees of nodes
     *  - power-law exponent
     *  - edge count in the subgraph
     */
    public HyperbolicPattern asHyperbolic(Subgraph g) {
        Map<Long, Integer> degrees = g.getDegrees();
        double exponent = g.estimateExponent();
        int edgeCount = g.getEdgeCount();
        return new HyperbolicPattern(degrees, exponent, edgeCount);
    }

    /**
     * Utility: for a subgraph g, build the 5 patterns
     * and pick the one with minimal MDL cost (heuristic).
     */
    public Pattern bestPatternFor(Subgraph g,
                                  GraphAccessor graph,
                                  MDLComputer mdlComputer) {

        List<Pattern> candidates = new ArrayList<>();
        candidates.add(asClique(g));
        candidates.add(asStar(g));
        candidates.add(asBipartiteCore(g));
        candidates.add(asChain(g));
        candidates.add(asHyperbolic(g));

        Pattern best = null;
        double bestCost = Double.POSITIVE_INFINITY;

        for (Pattern p : candidates) {
            double cost = mdlComputer.computeCost(p, g, graph);
            if (cost < bestCost) {
                bestCost = cost;
                best = p;
            }
        }

        return best;
    }
}
