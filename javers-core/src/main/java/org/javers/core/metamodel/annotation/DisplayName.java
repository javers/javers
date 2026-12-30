package org.javers.core.metamodel.annotation;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Use {@code @DisplayName} to explicitly mark a field or getter as part of the display name
 * of an Entity, overriding the heuristic rules in {@code DisplayNamePropertyGuesser}.
 * Value Objects have no display name, so on a Value Object it has no effect.
 * <br/><br/>
 *
 * Meant for Primitive or Value properties which have a good String representation.
 * <br/>
 * Still, it can be used for properties of complex types like Collection,
 * Value Object or Entity. In that case, the toString() of the stored value is shown,
 * e.g. {@code Person/1} for a reference to an Entity.
 *
 * <h3>Single-part example</h3>
 * <pre>{@code
 * class Product {
 *     @Id
 *     private String sku;
 *
 *     @DisplayName
 *     private String internalCode;
 *
 *     private String description;
 * }
 * }</pre>
 * <p>
 * Display name: {@code product.getInternalCode()}
 *
 * <h3>Two-part example</h3>
 * When annotated on multiple members, their values are concatenated with a space,
 * sorted by {@link #order()}:
 * <pre>{@code
 * class Employee {
 *     @Id
 *     private Long id;
 *
 *     @DisplayName(order = 1)
 *     private String given;
 *
 *     @DisplayName(order = 2)
 *     private String family;
 *
 *     private int age;
 * }
 * }</pre>
 * <p>
 * Display name: {@code employee.getGiven() + " " + employee.getFamily()}
 *
 * <h3>Order</h3>
 * {@link #order()} is optional, but recommended when annotating multiple members:
 * it makes the order of the display name parts stable.
 * <br/>
 * Without it, the parts follow the order in which JaVers scans the members,
 * which is not always the declaration order:
 * <ul>
 *     <li>Field mapping: fields of a class come before fields of its superclass.</li>
 *     <li>Getter mapping: the order of getters is decided by the JVM
 *         ({@code Class.getDeclaredMethods()}) and may differ from the declaration order.</li>
 * </ul>
 */
@Target({METHOD, FIELD})
@Retention(RUNTIME)
public @interface DisplayName {

    /**
     * Position of this member in the display name, lower first.
     */
    int order() default 0;
}