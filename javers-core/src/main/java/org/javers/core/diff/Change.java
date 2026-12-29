package org.javers.core.diff;

import org.javers.common.string.PrettyValuePrinter;
import org.javers.core.Javers;
import org.javers.core.commit.CommitMetadata;
import org.javers.core.diff.changetype.NewObject;
import org.javers.core.diff.changetype.ObjectRemoved;
import org.javers.core.diff.changetype.ReferenceChange;
import org.javers.core.diff.changetype.ValueChange;
import org.javers.core.diff.changetype.container.ContainerChange;
import org.javers.core.diff.changetype.container.ListChange;
import org.javers.core.diff.changetype.map.MapChange;
import org.javers.core.metamodel.object.GlobalId;
import org.javers.core.metamodel.object.InstanceId;

import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;

import static org.javers.common.validation.Validate.*;

/**
 * Change represents an <b>atomic</b> difference between two objects.
 * <br><br>
 *
 * There are several types fo change:
 * {@link ValueChange}, {@link ReferenceChange}, {@link ListChange}, {@link NewObject}, {@link ObjectRemoved},
 * {@link ContainerChange}, {@link MapChange}.
 * See the inheritance hierarchy for the complete list.
 * <br><br>
 *
 * @see Diff
 * @author bartosz walacik
 */
public abstract class Change implements Serializable {

    private final SnapshotSource snapshotSource; //optional, can't use Optional here, because it isn't Serializable
    private final GlobalId affectedCdoId;
    private transient Object affectedCdo;  //optional

    protected Change(GlobalId affectedCdoId, Optional<Object> affectedCdo) {
        this(affectedCdoId, affectedCdo.orElse(null), null);
    }

    /**
     * @param affectedCdoId not null
     * @param affectedCdo nullable, present for {@code javers.compare()} and {@code javers.commit()}
     * @param snapshotSource nullable, present for {@code javers.commit()} and {@code javers.findChanges()}
     */
    protected Change(GlobalId affectedCdoId, Object affectedCdo, SnapshotSource snapshotSource) {
        argumentIsNotNull(affectedCdoId);
        argumentCheck(!(affectedCdo instanceof Optional), "affectedCdo should be the domain object or null, not Optional");
        this.affectedCdoId = affectedCdoId;
        this.affectedCdo = affectedCdo;
        this.snapshotSource = snapshotSource;
    }

    /**
     * Affected domain object GlobalId
     */
    public GlobalId getAffectedGlobalId() {
        return affectedCdoId;
    }

    /**
     * Affected domain object local Id (value under @Id property)
     */
    public Object getAffectedLocalId() {
        if (affectedCdoId instanceof InstanceId){
            return ((InstanceId) affectedCdoId).getCdoId();
        }
        return null;
    }

    /**
     * Affected domain object.
     * Depending on concrete Change type,
     * it could be a new Object, removed Object or a new version of a changed Object.
     * <br/><br/>
     *
     * <b>Optional</b> - available only for freshly generated diff.
     * Not available for Changes read from JaversRepository
     */
    public Optional<Object> getAffectedObject() {
        return Optional.ofNullable(affectedCdo);
    }

    /**
     * Empty if change is calculated by {@link Javers#compare(Object, Object)}
     */
    public Optional<CommitMetadata> getCommitMetadata() {
        return Optional.ofNullable(snapshotSource).map(SnapshotSource::getCommitMetadata);
    }

    /**
     * Version of the affected object's snapshot from this change's commit, the state after the change.
     * <br/>
     * Empty if change is calculated by {@link Javers#compare(Object, Object)},
     * or if the commit created no snapshot of the affected object
     * (when a custom comparator's compare() finds a change, but its equals() doesn't)
     */
    public Optional<Long> getSnapshotVersionAfterChange() {
        return Optional.ofNullable(snapshotSource).flatMap(SnapshotSource::getVersion);
    }

    /**
     * Pretty print with default dates formatting
     */
    @Override
    public String toString() {
        return this.getClass().getSimpleName() + "{ " +prettyPrint(PrettyValuePrinter.getDefault()) +" }";
    }

    public abstract String prettyPrint(PrettyValuePrinter valuePrinter);

    void setAffectedCdo(Object affectedCdo) {
        argumentIsNotNull(affectedCdo);
        conditionFulfilled(this.affectedCdo == null, "affectedCdo already set");
        this.affectedCdo = affectedCdo;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj instanceof Change) {
            Change that = (Change) obj;
            return Objects.equals(this.affectedCdoId, that.affectedCdoId);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.affectedCdoId);
    }
}
