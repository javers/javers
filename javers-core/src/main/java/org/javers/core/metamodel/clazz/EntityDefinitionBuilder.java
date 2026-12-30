package org.javers.core.metamodel.clazz;

import org.javers.common.collections.Arrays;
import org.javers.common.validation.Validate;

import java.util.ArrayList;
import java.util.List;

import static java.util.Collections.*;

/**
 * Fluent builder for {@link EntityDefinition},
 * allows to set all optional attributes:
 * Id-properties, ignoredProperties and typeAlias, for example:
 * <pre>
 * EntityDefinitionBuilder.entityDefinition(Person.class)
 *    .withIdPropertyName("firstName")
 *    .withIdPropertyName("lastName")
 *    .withIgnoredProperties(ignoredProperties)
 *    .withTypeName("typeName")
 *    .build();
 *</pre>
 *
 * @since 1.4
 * @author bartosz.walacik
 */
public class EntityDefinitionBuilder extends ClientsClassDefinitionBuilder<EntityDefinitionBuilder>{
    private List<String> idPropertyNames = new ArrayList<>();
    private List<String> displayNamePropertyNames = new ArrayList<>();
    private boolean shallowReference;

    EntityDefinitionBuilder(Class<?> entity) {
        super(entity);
    }

    public static EntityDefinitionBuilder entityDefinition(Class<?> entity) {
        return new EntityDefinitionBuilder(entity);
    }

    public EntityDefinitionBuilder withIdPropertyName(String idPropertyName) {
        Validate.argumentIsNotNull(idPropertyName);
        if (!idPropertyNames.contains(idPropertyName)) {
            idPropertyNames.add(idPropertyName);
        }
        return this;
    }

    public EntityDefinitionBuilder withIdPropertyNames(String... idPropertyNames) {
        Validate.argumentIsNotNull(idPropertyNames);
        return withIdPropertyNames((List) Arrays.asList(idPropertyNames));
    }

    public EntityDefinitionBuilder withIdPropertyNames(List<String> idPropertyNames) {
        Validate.argumentIsNotNull(idPropertyNames);
        idPropertyNames.forEach(this::withIdPropertyName);
        return this;
    }

    /**
     * Properties which make up the display name, in the order their values are joined.
     * Overrides {@code @DisplayName} annotations and the default heuristic.
     * Which properties fit, see {@link org.javers.core.metamodel.annotation.DisplayName}.
     * <br/><br/>
     *
     * Applies only to this class, not to its subclasses.
     * A subclass inferred from this Entity (not registered by itself)
     * inherits the Id mapping, but works out its own display name properties:
     * its {@code @DisplayName} annotations (also inherited from this class),
     * otherwise the default heuristic.
     * To set display name properties of a subclass explicitly, register it with its own EntityDefinition.
     */
    public EntityDefinitionBuilder withDisplayNamePropertyNames(String... displayNamePropertyNames) {
        Validate.argumentIsNotNull(displayNamePropertyNames);
        for (String displayNamePropertyName : displayNamePropertyNames) {
            Validate.argumentIsNotNull(displayNamePropertyName);
            if (!this.displayNamePropertyNames.contains(displayNamePropertyName)) {
                this.displayNamePropertyNames.add(displayNamePropertyName);
            }
        }
        return this;
    }

    public EntityDefinitionBuilder withShallowReference(){
        this.shallowReference = true;
        return this;
    }

    @Override
    public EntityDefinition build() {
        return new EntityDefinition(this);
    }

    List<String> getIdPropertyNames() {
        return idPropertyNames;
    }

    List<String> getDisplayNamePropertyNames() {
        return displayNamePropertyNames;
    }

    boolean isShallowReference() {
        return shallowReference;
    }
}
