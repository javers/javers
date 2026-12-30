package org.javers.core.metamodel.property;

/**
 * How a property is annotated with {@link org.javers.core.metamodel.annotation.DisplayName}
 */
public final class DisplayNameAnnConfig {
    private static final DisplayNameAnnConfig NONE = new DisplayNameAnnConfig(false, 0);

    private final boolean hasDisplayNameAnn;
    private final int order;

    public DisplayNameAnnConfig(boolean hasDisplayNameAnn, int order) {
        this.hasDisplayNameAnn = hasDisplayNameAnn;
        this.order = order;
    }

    /**
     * Not annotated
     */
    public static DisplayNameAnnConfig none() {
        return NONE;
    }

    public boolean hasDisplayNameAnn() {
        return hasDisplayNameAnn;
    }

    /**
     * Value of {@link org.javers.core.metamodel.annotation.DisplayName#order()}, 0 when not annotated
     */
    public int getOrder() {
        return order;
    }
}
