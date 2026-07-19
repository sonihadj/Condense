package condense.patterns;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Supergraph {

    private final List<Supernode> nodes;
    private final List<Superedge> edges;

    public Supergraph(List<Supernode> nodes, List<Superedge> edges) {
        this.nodes = new ArrayList<>(nodes);
        this.edges = new ArrayList<>(edges);
    }

    public List<Supernode> getNodes() {
        return Collections.unmodifiableList(nodes);
    }

    public List<Superedge> getEdges() {
        return Collections.unmodifiableList(edges);
    }
}
