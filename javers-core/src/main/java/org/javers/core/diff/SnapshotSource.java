package org.javers.core.diff;

import org.javers.core.commit.CommitMetadata;
import org.javers.core.metamodel.object.CdoSnapshot;

import java.io.Serializable;

import static org.javers.common.validation.Validate.argumentIsNotNull;

/**
 * Where a {@link Change} calculated from the JaversRepository comes from:
 * the commit and the version of the snapshot of the affected object.
 * <br/>
 * Not present for Changes calculated by {@code javers.compare()}.
 */
public final class SnapshotSource implements Serializable {
    private final CommitMetadata commitMetadata;
    private final long version;

    public SnapshotSource(CdoSnapshot snapshot) {
        this(snapshot.getCommitMetadata(), snapshot.getVersion());
    }

    /**
     * Only for the Change JSON deserializer, which has no snapshot
     */
    public SnapshotSource(CommitMetadata commitMetadata, long version) {
        argumentIsNotNull(commitMetadata);
        this.commitMetadata = commitMetadata;
        this.version = version;
    }

    public CommitMetadata getCommitMetadata() {
        return commitMetadata;
    }

    /**
     * Version of the affected object's snapshot from the change's commit, the state after the change.
     */
    public long getVersion() {
        return version;
    }

    @Override
    public String toString() {
        return "SnapshotSource{commit: " + commitMetadata.getId() + ", version: " + version + "}";
    }
}
