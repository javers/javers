package org.javers.core.metamodel.annotation;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Use {@code @Id} to map a unique identifier (field or getter) for an {@code Entity}.
 *
 * <h3>Example</h3>
 * <pre>{@code
 * class Person {
 *     @Id
 *     private String login;
 *
 *     private String name;
 * }
 * }</pre>
 *
 * @author bartosz walacik
 */
@Target({METHOD, FIELD})
@Retention(RUNTIME)
public @interface Id {
}
