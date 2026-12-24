package org.javers.common.reflection;

import java.io.Serializable;

/**
 * Same shape as the TreeMap hierarchy, but independent of the JDK version
 * (since Java 21, SortedMap has a new parent interface, SequencedMap).
 */
class HierarchyTestClasses {

    interface Root {}

    interface Middle extends Root {}

    interface Leaf extends Middle {}

    static abstract class Parent implements Root {}

    static class Child extends Parent implements Leaf, Cloneable, Serializable {}
}
