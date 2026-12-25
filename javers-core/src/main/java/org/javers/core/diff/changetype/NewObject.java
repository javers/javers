package org.javers.core.diff.changetype;

import org.javers.core.diff.SnapshotSource;
import org.javers.common.string.PrettyValuePrinter;
import org.javers.common.validation.Validate;
import org.javers.core.diff.Change;
import org.javers.core.metamodel.object.GlobalId;


/**
 * New object added to a graph
 *
 * @author bartosz walacik
 */
public final class NewObject extends Change {

    /**
     * @param newId not null
     * @param newCdo nullable, present for {@code javers.compare()} and {@code javers.commit()}
     * @param snapshotSource nullable, present for {@code javers.commit()} and {@code javers.findChanges()}
     */
    public NewObject(GlobalId newId, Object newCdo, SnapshotSource snapshotSource) {
        super(newId, newCdo, snapshotSource);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj instanceof NewObject) {
            NewObject that = (NewObject) obj;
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
        return "new object: " + getAffectedGlobalId().value();
    }
}
