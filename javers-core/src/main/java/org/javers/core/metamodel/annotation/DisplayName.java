package org.javers.core.metamodel.annotation;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Use {@code @DisplayName} to explicitly mark a field or getter as part of the display name
 * for an entity or value object, overriding the heuristic rules in {@code DisplayFieldGuesser}.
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
 * When annotated on multiple members, candidate fields are collected in member declaration order
 * and concatenated with a space:
 * <pre>{@code
 * class Employee {
 *     @Id
 *     private Long id;
 *
 *     @DisplayName
 *     private String given;
 *
 *     @DisplayName
 *     private String family;
 *
 *     private int age;
 * }
 * }</pre>
 * <p>
 * Display name: {@code employee.getGiven() + " " + employee.getFamily()}
 */
@Target({METHOD, FIELD})
@Retention(RUNTIME)
public @interface DisplayName {
}