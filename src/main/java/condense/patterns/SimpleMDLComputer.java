package condense.patterns;

/**
 * Heuristic MDL proxy:
 * cost = wModel * modelEdges + wMissing * missingEdges + wExtra * extraEdges
 */
public class SimpleMDLComputer implements MDLComputer {

    private final double wModel;
    private final double wMissing;
    private final double wExtra;

    public SimpleMDLComputer() {
        this(1.0, 2.0, 2.0);
    }

    public SimpleMDLComputer(double wModel, double wMissing, double wExtra) {
        this.wModel = wModel;
        this.wMissing = wMissing;
        this.wExtra = wExtra;
    }

    @Override
    public double computeCost(Pattern pattern, Subgraph subgraph, GraphAccessor graph) {
        int modelEdges = pattern.numberOfEdges();
        int missing = pattern.numberOfMissingEdges(graph);
        int actualEdges = subgraph.getEdgeCount();

        // Edges present in the subgraph but not explained by the pattern.
        int modeledPresent = modelEdges - missing;
        int extra = actualEdges - modeledPresent;
        if (extra < 0) {
            extra = 0;
        }

        return (wModel * modelEdges) + (wMissing * missing) + (wExtra * extra);
    }
}
