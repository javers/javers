package org.javers.core.diff.changetype;

import org.javers.core.diff.SnapshotSource;
import org.javers.core.commit.CommitMetadata;
import org.javers.core.metamodel.object.GlobalId;
import java.util.Optional;
import static org.javers.common.validation.Validate.argumentsAreNotNull;

public class PropertyChangeMetadata {
    private final GlobalId affectedCdoId;
    private final String propertyName;
    private final Optional<SnapshotSource> snapshotSource;
    private final PropertyChangeType changeType;

    /**
     * @param snapshotSource empty for {@code javers.compare()}
     */
    public PropertyChangeMetadata(GlobalId affectedCdoId, String propertyName, Optional<SnapshotSource> snapshotSource, PropertyChangeType changeType) {
        argumentsAreNotNull(affectedCdoId, propertyName, snapshotSource, changeType);
        this.affectedCdoId = affectedCdoId;
        this.propertyName = propertyName;
        this.snapshotSource = snapshotSource;
        this.changeType = changeType;
    }

    public GlobalId getAffectedCdoId() {
        return affectedCdoId;
    }

    public String getPropertyName() {
        return propertyName;
    }

    public Optional<CommitMetadata> getCommitMetadata() {
        return snapshotSource.map(SnapshotSource::getCommitMetadata);
    }

    Optional<SnapshotSource> getSnapshotSource() {
        return snapshotSource;
    }

    public PropertyChangeType getChangeType() {
        return changeType;
    }
}
