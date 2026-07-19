package condense.neo4j;

import condense.patterns.CondenseMDLComputer;
import condense.patterns.MDLComputer;
import condense.patterns.Pattern;
import condense.patterns.PatternFactory;
import condense.patterns.Subgraph;
import condense.patterns.SubgraphImpl;
import condense.patterns.Superedge;
import condense.patterns.Supergraph;
import condense.patterns.SupergraphBuilder;
import condense.patterns.Supernode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.neo4j.graphdb.Node;
import org.neo4j.graphdb.Transaction;
import org.neo4j.procedure.Context;
import org.neo4j.procedure.Description;
import org.neo4j.procedure.Mode;
import org.neo4j.procedure.Name;
import org.neo4j.procedure.Procedure;

public class CondenseProcedures {

    @Context
    public Transaction tx;

    @Procedure(name = "condense.bestPattern", mode = Mode.READ)
    @Description("CALL condense.bestPattern(label, idProperty, ids, relType) "
            + "YIELD patternType, cost, nodeIds, details")
    public Stream<BestPatternResult> bestPattern(
            @Name("label") String label,
            @Name("idProperty") String idProperty,
            @Name("ids") List<Object> ids,
            @Name(value = "relType", defaultValue = "") String relType) {

        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("label is required");
        }
        if (idProperty == null || idProperty.isBlank()) {
            throw new IllegalArgumentException("idProperty is required");
        }
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("ids must be a non-empty list");
        }

        Map<Long, Node> nodeById = loadNodes(label, idProperty, ids);
        if (nodeById.isEmpty()) {
            throw new IllegalArgumentException("no nodes matched the given ids");
        }

        Set<Long> nodeIds = nodeById.keySet();
        GraphAccessorNeo4j graph = new GraphAccessorNeo4j(tx, label, idProperty, relType, nodeById);
        Subgraph subgraph = new SubgraphImpl(nodeIds, graph);

        MDLComputer mdl = new CondenseMDLComputer();
        PatternFactory factory = new PatternFactory();
        Pattern best = factory.bestPatternFor(subgraph, graph, mdl);
        double cost = mdl.computeCost(best, subgraph, graph);

        Map<String, Object> details = patternDetails(best);
        return Stream.of(new BestPatternResult(best.getType().name(), cost, new ArrayList<>(nodeIds), details));
    }

    @Procedure(name = "condense.supergraph", mode = Mode.READ)
    @Description("CALL condense.supergraph(label, idProperty, ids, relType) "
            + "YIELD supernodes, superedges")
    public Stream<SupergraphResult> supergraph(
            @Name("label") String label,
            @Name("idProperty") String idProperty,
            @Name("ids") List<Object> ids,
            @Name(value = "relType", defaultValue = "") String relType) {

        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("label is required");
        }
        if (idProperty == null || idProperty.isBlank()) {
            throw new IllegalArgumentException("idProperty is required");
        }
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("ids must be a non-empty list");
        }

        Map<Long, Node> nodeById = loadNodes(label, idProperty, ids);
        if (nodeById.isEmpty()) {
            throw new IllegalArgumentException("no nodes matched the given ids");
        }

        GraphAccessorNeo4j graph = new GraphAccessorNeo4j(tx, label, idProperty, relType, nodeById);
        List<Set<Long>> components = connectedComponents(nodeById.keySet(), graph);
        List<Subgraph> subgraphs = new ArrayList<>();
        for (Set<Long> comp : components) {
            subgraphs.add(new SubgraphImpl(comp, graph));
        }

        MDLComputer mdl = new CondenseMDLComputer();
        SupergraphBuilder builder = new SupergraphBuilder();
        Supergraph sg = builder.build(subgraphs, graph, mdl);

        List<Map<String, Object>> supernodes = new ArrayList<>();
        for (Supernode sn : sg.getNodes()) {
            Pattern p = sn.getPattern();
            Map<String, Object> details = patternDetails(p);
            double cost = mdl.computeCost(p, new SubgraphImpl(sn.getNodeIds(), graph), graph);

            List<Long> nodeIds = new ArrayList<>(sn.getNodeIds());
            Collections.sort(nodeIds);

            Map<String, Object> row = new HashMap<>();
            row.put("id", sn.getId());
            row.put("patternType", p.getType().name());
            row.put("cost", cost);
            row.put("nodeIds", nodeIds);
            row.put("details", details);
            supernodes.add(row);
        }

        List<Map<String, Object>> superedges = new ArrayList<>();
        for (Superedge e : sg.getEdges()) {
            Map<String, Object> row = new HashMap<>();
            row.put("sourceId", e.getSourceId());
            row.put("targetId", e.getTargetId());
            row.put("weight", e.getWeight());
            superedges.add(row);
        }

        return Stream.of(new SupergraphResult(supernodes, superedges));
    }

    private Map<Long, Node> loadNodes(String label, String idProperty, List<Object> ids) {
        Map<Long, Node> nodeById = new HashMap<>();
        for (Object raw : ids) {
            Long id = toLongId(raw);
            if (id == null) {
                continue;
            }
            Node n = tx.findNode(org.neo4j.graphdb.Label.label(label), idProperty, id);
            if (n != null) {
                nodeById.put(id, n);
            }
        }
        return nodeById;
    }

    private List<Set<Long>> connectedComponents(Set<Long> nodeIds, GraphAccessorNeo4j graph) {
        List<Set<Long>> components = new ArrayList<>();
        Set<Long> unvisited = new HashSet<>(nodeIds);

        while (!unvisited.isEmpty()) {
            Long start = unvisited.iterator().next();
            Set<Long> comp = new HashSet<>();
            Deque<Long> queue = new ArrayDeque<>();
            queue.add(start);
            unvisited.remove(start);

            while (!queue.isEmpty()) {
                Long u = queue.poll();
                comp.add(u);
                for (Long v : graph.getNeighbors(u)) {
                    if (unvisited.remove(v)) {
                        queue.add(v);
                    }
                }
            }
            components.add(comp);
        }

        return components;
    }

    private Long toLongId(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private Map<String, Object> patternDetails(Pattern p) {
        Map<String, Object> details = new HashMap<>();
        switch (p.getType()) {
            case STAR:
                var star = (condense.patterns.StarPattern) p;
                details.put("center", star.getCenterId());
                details.put("spokes", new ArrayList<>(star.getSpokes()));
                break;
            case BIPARTITE_CORE:
                var bc = (condense.patterns.BipartiteCorePattern) p;
                details.put("left", new ArrayList<>(bc.getLeft()));
                details.put("right", new ArrayList<>(bc.getRight()));
                break;
            case CHAIN:
                var ch = (condense.patterns.ChainPattern) p;
                details.put("order", new ArrayList<>(ch.getOrderedNodes()));
                break;
            case HYPERBOLIC:
                var hs = (condense.patterns.HyperbolicPattern) p;
                details.put("exponent", hs.getExponent());
                details.put("edgeCount", hs.numberOfEdges());
                break;
            case CLIQUE:
            default:
                details.put("size", p.getNodeIds().size());
                break;
        }
        return details;
    }

    public static class BestPatternResult {
        public String patternType;
        public double cost;
        public List<Long> nodeIds;
        public Map<String, Object> details;

        public BestPatternResult(String patternType,
                                 double cost,
                                 List<Long> nodeIds,
                                 Map<String, Object> details) {
            this.patternType = patternType;
            this.cost = cost;
            this.nodeIds = nodeIds;
            this.details = details;
        }
    }

    public static class SupergraphResult {
        public List<Map<String, Object>> supernodes;
        public List<Map<String, Object>> superedges;

        public SupergraphResult(List<Map<String, Object>> supernodes,
                                List<Map<String, Object>> superedges) {
            this.supernodes = supernodes;
            this.superedges = superedges;
        }
    }
}
