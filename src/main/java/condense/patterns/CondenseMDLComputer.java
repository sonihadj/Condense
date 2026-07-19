package condense.patterns;

import java.util.Set;

/**
 * MDL scoring closer to CONDENSE (Module B):
 * L(omega) + L(E+_omega) + L(E-_omega).
 *
 * This is still a local (per-subgraph) approximation:
 * - Uses subgraph size when global |V| is unavailable.
 * - Uses subgraph edges as the "true" adjacency inside g.
 */
public class CondenseMDLComputer implements MDLComputer {

    @Override
    public double computeCost(Pattern pattern, Subgraph subgraph, GraphAccessor graph) {
        int n = graph.getNodeCount();
        if (n <= 0) {
            n = subgraph.getNodeIds().size();
        }

        int nodeCount = subgraph.getNodeIds().size();
        int totalPossible = nodeCount * (nodeCount - 1) / 2;
        int actualEdges = subgraph.getEdgeCount();

        double lOmega = encodingCost(pattern, n, totalPossible, actualEdges);

        int modelEdges = pattern.numberOfEdges();
        int falsePos = pattern.numberOfMissingEdges(graph); // edges induced by model but missing in graph
        int modeledPresent = modelEdges - falsePos;
        if (modeledPresent < 0) {
            modeledPresent = 0;
        }
        int falseNeg = actualEdges - modeledPresent; // edges in graph missing from model
        if (falseNeg < 0) {
            falseNeg = 0;
        }

        int ePlusSize = modelEdges;
        int eMinusSize = Math.max(0, totalPossible - modelEdges);

        double lEPlus = errorCost(ePlusSize, falsePos);
        double lEMinus = errorCost(eMinusSize, falseNeg);

        return lOmega + lEPlus + lEMinus;
    }

    private double encodingCost(Pattern pattern, int n, int totalPossible, int actualEdges) {
        switch (pattern.getType()) {
            case STAR:
                return encodeStar((StarPattern) pattern, n);
            case CLIQUE:
                return encodeClique(pattern, n);
            case BIPARTITE_CORE:
                return encodeBipartite((BipartiteCorePattern) pattern, n);
            case CHAIN:
                return encodeChain((ChainPattern) pattern, n);
            case HYPERBOLIC:
                return encodeHyperbolic((HyperbolicPattern) pattern, n, totalPossible, actualEdges);
            default:
                return Double.POSITIVE_INFINITY;
        }
    }

    // Eq. (3)
    private double encodeStar(StarPattern st, int n) {
        int size = st.getNodeIds().size();
        int spokes = Math.max(0, size - 1);
        return rissanen(spokes) + log2(n) + log2Choose(n - 1, spokes);
    }

    // Eq. (4)
    private double encodeClique(Pattern fc, int n) {
        int size = fc.getNodeIds().size();
        return rissanen(size) + log2Choose(n, size);
    }

    // Eq. (5)
    private double encodeBipartite(BipartiteCorePattern bc, int n) {
        int left = bc.getLeft().size();
        int right = bc.getRight().size();
        return rissanen(left) + rissanen(right)
                + log2Choose(n, left)
                + log2Choose(n, right);
    }

    // Eq. (6)
    private double encodeChain(ChainPattern ch, int n) {
        int size = ch.getOrderedNodes().size();
        double sum = 0.0;
        for (int i = 1; i <= size; i++) {
            int term = n - i + 1;
            if (term <= 1) {
                continue;
            }
            sum += log2(term);
        }
        return rissanen(Math.max(0, size - 1)) + sum;
    }

    // Eq. (7)
    private double encodeHyperbolic(HyperbolicPattern hs, int n, int totalPossible, int actualEdges) {
        int size = hs.getNodeDegrees().size();
        int present = actualEdges;
        int missing = Math.max(0, totalPossible - actualEdges);

        double exponentBits = encodeExponent(hs.getExponent());
        double edgeCountBits = log2(Math.max(1, actualEdges));
        double edgeMatrixBits = bitEntropyCost(present, missing);

        return exponentBits
                + rissanen(size)
                + log2Choose(n, size)
                + edgeCountBits
                + edgeMatrixBits;
    }

    // Eq. (8)-(9)
    private double errorCost(int universeSize, int ones) {
        int zeros = Math.max(0, universeSize - ones);
        if (universeSize <= 1) {
            return 0.0;
        }
        return log2(universeSize) + bitEntropyCost(ones, zeros);
    }

    private double bitEntropyCost(int ones, int zeros) {
        int total = ones + zeros;
        if (total <= 0 || ones == 0 || zeros == 0) {
            return 0.0;
        }
        double p1 = (double) ones / (double) total;
        double p0 = 1.0 - p1;
        double l1 = -log2(p1);
        double l0 = -log2(p0);
        return ones * l1 + zeros * l0;
    }

    // Rissanen's universal code length for integers (approximation).
    private double rissanen(int n) {
        if (n <= 1) {
            return 0.0;
        }
        double result = 0.0;
        double x = n;
        while (x > 1.0) {
            result += log2(x);
            x = log2(x);
        }
        return result + 1.0;
    }

    private double encodeExponent(double exponent) {
        double abs = Math.abs(exponent);
        int scaled = (int) Math.round(abs * 1000.0);
        return rissanen(Math.max(1, scaled));
    }

    private double log2Choose(int n, int k) {
        if (k < 0 || k > n) {
            return 0.0;
        }
        if (k == 0 || k == n) {
            return 0.0;
        }
        int kk = Math.min(k, n - k);
        double sum = 0.0;
        for (int i = 1; i <= kk; i++) {
            sum += log2(n - kk + i) - log2(i);
        }
        return sum;
    }

    private double log2(double x) {
        return Math.log(x) / Math.log(2.0);
    }
}
