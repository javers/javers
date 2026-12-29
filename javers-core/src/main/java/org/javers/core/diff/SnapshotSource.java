package org.javers.core.diff;

import org.javers.core.commit.CommitMetadata;
import org.javers.core.metamodel.object.CdoSnapshot;

import java.io.Serializable;
import java.util.Optional;

import static org.javers.common.validation.Validate.argumentIsNotNull;

/**
 * Where a {@link Change} calculated from the JaversRepository comes from:
 * the commit and the version of the snapshot of the affected object.
 * <br/>
 * Not present for Changes calculated by {@code javers.compare()}.
 */
public final class SnapshotSource implements Serializable {
    private final CommitMetadata commitMetadata;
    private final Long version; //optional, can't use Optional here, because it isn't Serializable

    public SnapshotSource(CdoSnapshot snapshot) {
        this(snapshot.getCommitMetadata(), snapshot.getVersion());
    }

    /**
     * @param version nullable, null when the commit created no snapshot of the affected object
     */
    public SnapshotSource(CommitMetadata commitMetadata, Long version) {
        argumentIsNotNull(commitMetadata);
        this.commitMetadata = commitMetadata;
        this.version = version;
    }

    public CommitMetadata getCommitMetadata() {
        return commitMetadata;
    }

    /**
     * Version of the affected object's snapshot from the change's commit, the state after the change.
     * Empty when the commit created no snapshot of this object.
     */
    public Optional<Long> getVersion() {
        return Optional.ofNullable(version);
    }

    @Override
    public String toString() {
        return "SnapshotSource{commit: " + commitMetadata.getId() + ", version: " + version + "}";
    }
}
