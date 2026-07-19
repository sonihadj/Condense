package condense.patterns;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class SupergraphBuilder {

    private final PatternFactory factory;

    public SupergraphBuilder() {
        this.factory = new PatternFactory();
    }

    public Supergraph build(List<Subgraph> subgraphs,
                            GraphAccessor graph,
                            MDLComputer mdlComputer) {
        List<Supernode> supernodes = new ArrayList<>();
        for (int i = 0; i < subgraphs.size(); i++) {
            Subgraph g = subgraphs.get(i);
            Pattern best = factory.bestPatternFor(g, graph, mdlComputer);
            supernodes.add(new Supernode(i, best));
        }

        List<Superedge> superedges = new ArrayList<>();
        for (int i = 0; i < supernodes.size(); i++) {
            for (int j = i + 1; j < supernodes.size(); j++) {
                Supernode a = supernodes.get(i);
                Supernode b = supernodes.get(j);
                int w = countEdgesBetween(a.getNodeIds(), b.getNodeIds(), graph);
                if (w > 0) {
                    superedges.add(new Superedge(a.getId(), b.getId(), w));
                }
            }
        }

        return new Supergraph(supernodes, superedges);
    }

    private int countEdgesBetween(Set<Long> a, Set<Long> b, GraphAccessor graph) {
        if (a.isEmpty() || b.isEmpty()) {
            return 0;
        }
        Set<Long> small = a;
        Set<Long> large = b;
        if (a.size() > b.size()) {
            small = b;
            large = a;
        }

        Set<Long> largeSet = (large instanceof HashSet) ? large : new HashSet<>(large);
        int count = 0;
        for (Long u : small) {
            for (Long v : graph.getNeighbors(u)) {
                if (largeSet.contains(v)) {
                    count++;
                }
            }
        }
        return count;
    }
}
