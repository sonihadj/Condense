package condense.patterns;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class Supernode {

    private final long id;
    private final Pattern pattern;
    private final Set<Long> nodeIds;

    public Supernode(long id, Pattern pattern) {
        this.id = id;
        this.pattern = pattern;
        this.nodeIds = new HashSet<>(pattern.getNodeIds());
    }

    public long getId() {
        return id;
    }

    public Pattern getPattern() {
        return pattern;
    }

    public Set<Long> getNodeIds() {
        return Collections.unmodifiableSet(nodeIds);
    }
}
