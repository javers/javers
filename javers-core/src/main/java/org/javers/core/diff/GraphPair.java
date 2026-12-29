package org.javers.core.diff;

import org.javers.core.commit.CommitMetadata;
import org.javers.core.graph.ObjectGraph;
import org.javers.core.graph.ObjectNode;
import org.javers.core.metamodel.object.CdoSnapshot;
import org.javers.core.metamodel.object.GlobalId;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import static org.javers.common.collections.Sets.difference;
import static org.javers.common.validation.Validate.argumentIsNotNull;

/**
 * @author bartosz walacik
 */
public class GraphPair {

    private final ObjectGraph leftGraph;
    private final ObjectGraph rightGraph;

    private final Collection<ObjectNode> onlyOnLeft;
    private final Collection<ObjectNode> onlyOnRight;
    private final Collection<NodePair> matching;
    private final Map<GlobalId, CdoSnapshot> newSnapshots;
    private final CommitMetadata commitMetadata; //nullable

    GraphPair(ObjectGraph leftGraph, ObjectGraph rightGraph) {
        this(leftGraph, rightGraph, Collections.emptyMap(), null);
    }

    /**
     * @param newSnapshots not null, the snapshots created by the commit, empty for {@code javers.compare()}
     * @param commitMetadata nullable, used for objects without a new snapshot
     */
    public GraphPair(ObjectGraph leftGraph, ObjectGraph rightGraph, Map<GlobalId, CdoSnapshot> newSnapshots, CommitMetadata commitMetadata) {
        argumentIsNotNull(newSnapshots);
        this.leftGraph = leftGraph;
        this.rightGraph = rightGraph;

        Function<ObjectNode, String> hasher = objectNode -> objectNode.getGlobalId().value();

        this.onlyOnLeft = difference(leftGraph.nodes(), rightGraph.nodes(), hasher);
        this.onlyOnRight = difference(rightGraph.nodes(), leftGraph.nodes(), hasher);

        this.newSnapshots = newSnapshots;
        this.commitMetadata = commitMetadata;
        this.matching = NodeMatcher.match(leftGraph.nodes(), rightGraph.nodes(), id -> getSnapshotSource(id).orElse(null));
    }

    //for initial
    public GraphPair(ObjectGraph currentGraph) {
        this.leftGraph = new EmptyGraph();

        this.rightGraph = currentGraph;

        this.onlyOnLeft = Collections.emptySet();
        this.onlyOnRight = rightGraph.nodes();

        this.newSnapshots = Collections.emptyMap();
        this.commitMetadata = null;

        this.matching = Collections.emptyList();
    }

    public Collection<NodePair> getMatching() {
        return matching;
    }

    public Collection<ObjectNode> getOnlyOnLeft() {
        return onlyOnLeft;
    }

    public Collection<ObjectNode> getOnlyOnRight() {
        return onlyOnRight;
    }

    public Set<ObjectNode> getLeftNodeSet() {
        return leftGraph.nodes();
    }

    public Set<ObjectNode> getRightNodeSet() {
        return rightGraph.nodes();
    }

    /**
     * Empty for {@code javers.compare()}.
     * In {@code javers.commit()}, objects without a new snapshot get only the commit metadata, without a version
     */
    public Optional<SnapshotSource> getSnapshotSource(GlobalId affectedId) {
        CdoSnapshot newSnapshot = newSnapshots.get(affectedId);
        if (newSnapshot != null) {
            return Optional.of(new SnapshotSource(newSnapshot));
        }
        return Optional.ofNullable(commitMetadata).map(it -> new SnapshotSource(it, null));
    }
}
