package org.javers.core.metamodel.type;

import org.javers.common.exception.JaversException;
import org.javers.common.exception.JaversExceptionCode;
import org.javers.core.metamodel.clazz.EntityDefinition;
import org.javers.core.metamodel.scanner.ClassScan;
import org.slf4j.Logger;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * @author bartosz.walacik
 */
class EntityTypeFactory {
    private static final Logger logger = TypeMapper.logger;

    private final ManagedClassFactory managedClassFactory;

    EntityTypeFactory(ManagedClassFactory managedClassFactory) {
        this.managedClassFactory = managedClassFactory;
    }

    EntityType createEntity(EntityDefinition definition, ClassScan scan) {
        ManagedClass managedClass = managedClassFactory.create(definition, scan);

        List<JaversProperty> idProperties;
        if (definition.hasExplicitId()) {
            idProperties = managedClass.getProperties(definition.getIdPropertyNames());
        } else {
            idProperties = findDefaultIdProperties(managedClass, definition.isShallowReference());
        }

        validateDisplayNameConfig(definition, managedClass, scan);

        if (definition.isShallowReference()) {
            return new ShallowReferenceType(managedClass, idProperties, definition.getTypeName());
        }

        Supplier<List<JaversProperty>> displayNameProperties;
        if (definition.hasExplicitDisplayName()) {
            List<JaversProperty> explicit = managedClass.getProperties(definition.getDisplayNamePropertyNames());
            displayNameProperties = () -> explicit;
        } else {
            displayNameProperties = () -> findDefaultDisplayNameProperties(managedClass);
        }

        return new EntityType(managedClass, idProperties, displayNameProperties, definition.getTypeName());
    }

    /**
     * Warns about display name misconfigurations, which are ignored:
     * <ul>
     *     <li>display name properties from EntityDefinition of a ShallowReference Entity
     *         (its display name is always the type name and the Id),</li>
     *     <li>a property annotated with @DisplayName but ignored (e.g. @DiffIgnore):
     *         its value never gets to snapshots, so it can't be a part of the display name.</li>
     * </ul>
     */
    private void validateDisplayNameConfig(EntityDefinition definition, ManagedClass managedClass, ClassScan scan) {
        if (definition.isShallowReference()) {
            if (definition.hasExplicitDisplayName()) {
                logger.warn("display name properties {} of ShallowReference Entity {} are ignored, " +
                        "its display name is the type name and the Id",
                        definition.getDisplayNamePropertyNames(), managedClass.getBaseJavaClass().getName());
            }
            return;
        }

        scan.getProperties().stream()
                .filter(p -> p.hasDisplayNameAnn() && !managedClass.hasProperty(p.getName()))
                .forEach(p -> logger.warn("property '{}' of {} is annotated with @DisplayName but ignored by JaVers, " +
                        "so it won't be used in the display name",
                        p.getName(), managedClass.getBaseJavaClass().getName()));
    }

    /**
     * Entity for a subclass of the prototype.
     * Id properties are inherited from the prototype, displayName properties are recalculated.
     */
    EntityType spawn(EntityType prototype, ManagedClass managedClass, Optional<String> typeName) {

        // a subclass inherits Id mapping from its prototype (also explicit, from EntityDefinition),
        // but prototype.idProperty and child.idProperty are different objects
        // with (possibly) different return types, so we need to update Id pointer
        List<String> idPropertyNames = prototype.getIdProperties().stream()
                .map(JaversProperty::getName)
                .collect(Collectors.toList());

        return new EntityType(managedClass,
                managedClass.getProperties(idPropertyNames),
                () -> findDefaultDisplayNameProperties(managedClass),
                typeName);
    }

    /**
     * First - properties with @DisplayName, sorted by @DisplayName.order(),
     * DisplayNamePropertyGuesser over Primitive or Value properties as fallback.
     * <br/>
     * Resolves property types, so it can't be called while building the EntityType
     */
    private List<JaversProperty> findDefaultDisplayNameProperties(ManagedClass managedClass) {
        List<JaversProperty> withDisplayNameAnn = managedClass.getPropertiesWithDisplayNameAnn();
        if (!withDisplayNameAnn.isEmpty()) {
            return withDisplayNameAnn.stream()
                    .sorted(Comparator.comparingInt(JaversProperty::getDisplayNameOrder))
                    .collect(Collectors.toList());
        }

        List<String> propertyNames = managedClass.getManagedProperties(JaversProperty::isPrimitiveOrValueType).stream()
                .map(JaversProperty::getName)
                .collect(Collectors.toList());
        return managedClass.getProperties(DisplayNamePropertyGuesser.guessDisplayNameProperties(propertyNames));
    }

    /**
     * @throws JaversException ENTITY_WITHOUT_ID
     */
    private List<JaversProperty> findDefaultIdProperties(ManagedClass managedClass, boolean isShallowReference) {
        if (managedClass.getLooksLikeId().isEmpty()) {
            JaversExceptionCode code = isShallowReference ?
                    JaversExceptionCode.SHALLOW_REF_ENTITY_WITHOUT_ID :
                    JaversExceptionCode.ENTITY_WITHOUT_ID;
            throw new JaversException(code, managedClass.getBaseJavaClass().getName());
        }
        return managedClass.getLooksLikeId();
    }
}
