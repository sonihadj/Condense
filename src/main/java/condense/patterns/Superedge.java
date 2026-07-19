package condense.patterns;

public class Superedge {

    private final long sourceId;
    private final long targetId;
    private final int weight;

    public Superedge(long sourceId, long targetId, int weight) {
        this.sourceId = sourceId;
        this.targetId = targetId;
        this.weight = weight;
    }

    public long getSourceId() {
        return sourceId;
    }

    public long getTargetId() {
        return targetId;
    }

    public int getWeight() {
        return weight;
    }
}
