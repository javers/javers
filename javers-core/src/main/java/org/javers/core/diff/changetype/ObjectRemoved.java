package org.javers.core.diff.changetype;

import org.javers.core.diff.SnapshotSource;
import org.javers.common.string.PrettyValuePrinter;
import org.javers.common.validation.Validate;
import org.javers.core.diff.Change;
import org.javers.core.metamodel.object.GlobalId;


/**
 * Object removed from a graph
 *
 * @author bartosz walacik
 */
public final class ObjectRemoved extends Change {

    /**
     * @param removed not null
     * @param removedCdo nullable, present for {@code javers.compare()} and {@code javers.commit()}
     * @param snapshotSource nullable, present for {@code javers.commit()} and {@code javers.findChanges()}
     */
    public ObjectRemoved(GlobalId removed, Object removedCdo, SnapshotSource snapshotSource) {
        super(removed, removedCdo, snapshotSource);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj instanceof ObjectRemoved) {
            ObjectRemoved that = (ObjectRemoved) obj;
            return super.equals(that);
        }
        return false;
    }

    @Override
    public int hashCode() {
        return super.hashCode();
    }

    @Override
    public String prettyPrint(PrettyValuePrinter valuePrinter) {
        Validate.argumentIsNotNull(valuePrinter);
        return "object removed: " + getAffectedGlobalId().value();
    }
}
