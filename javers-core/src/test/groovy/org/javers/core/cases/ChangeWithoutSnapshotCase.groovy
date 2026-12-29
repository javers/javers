package org.javers.core.cases

import org.javers.core.Javers
import org.javers.core.JaversBuilder
import org.javers.core.diff.Change
import org.javers.core.diff.changetype.PropertyChangeMetadata
import org.javers.core.diff.changetype.ValueChange
import org.javers.core.diff.custom.CustomPropertyComparator
import org.javers.core.diff.custom.CustomValueComparator
import org.javers.core.metamodel.annotation.Id
import org.javers.core.metamodel.property.Property
import org.javers.repository.jql.QueryBuilder
import spock.lang.Specification

/**
 * commit() decides whether to create a snapshot with the same custom comparators
 * that the diff uses, not with the value's own equals()
 */
class ChangeWithoutSnapshotCase extends Specification {

    static class Label {
        String name
        String color

        @Override
        boolean equals(Object o) {
            o instanceof Label && ((Label) o).name == name
        }

        @Override
        int hashCode() {
            name.hashCode()
        }
    }

    static class Product {
        @Id
        int id
        Label label
    }

    def "should create a snapshot when a comparator stricter than equals() finds a change"() {
        given:
        def javers = JaversBuilder.javers()
                .registerValue(Label, new CustomValueComparator<Label>() {
                    boolean equals(Label a, Label b) {
                        a.name == b.name && a.color == b.color
                    }

                    String toString(Label value) {
                        value.name + ":" + value.color
                    }
                })
                .build()

        javers.commit("author", new Product(id: 1, label: new Label(name: "sale", color: "red")))

        when:
        def commit = javers.commit("author", new Product(id: 1, label: new Label(name: "sale", color: "blue")))

        then:
        commit.snapshots.size() == 1
        commit.snapshots[0].changed == ["label"]
        commit.changes.size() == 1
        commit.changes[0] instanceof ValueChange
        commit.changes[0].commitMetadata.isPresent()

        javers.findChanges(QueryBuilder.byInstanceId(1, Product).build())
                .find { it instanceof ValueChange }.right.color == "blue"
    }

    def "should create no snapshot when a comparator looser than equals() finds no change"() {
        given:
        def javers = JaversBuilder.javers()
                .registerValue(String, new CustomValueComparator<String>() {
                    boolean equals(String a, String b) {
                        a.equalsIgnoreCase(b)
                    }

                    String toString(String value) {
                        value.toLowerCase()
                    }
                })
                .build()

        def labelOwner = new LabelOwner(id: 1, text: "Sale")
        javers.commit("author", labelOwner)

        when:
        labelOwner.text = "SALE"
        def commit = javers.commit("author", labelOwner)

        then:
        commit.snapshots.size() == 0
        commit.changes.size() == 0
    }

    def "should set commit metadata on a change when CustomPropertyComparator finds it, but its equals() doesn't"() {
        given:
        def javers = javersWithInconsistentPriceComparator()
        javers.commit("author", new Offer(id: 1, price: new Price(cents: 100)))

        when:
        def commit = javers.commit("another author", new Offer(id: 1, price: new Price(cents: 101)), ["source": "import"])

        then:
        commit.snapshots.size() == 0
        commit.changes.size() == 1

        with(commit.changes[0]) {
            it instanceof ValueChange
            commitMetadata.get().id == commit.id
            commitMetadata.get().author == "another author"
            commitMetadata.get().properties == ["source": "import"]
            snapshotVersionAfterChange == Optional.empty()
        }
    }

    def "should keep commit metadata of a change without a snapshot in the Change JSON"() {
        given:
        def javers = javersWithInconsistentPriceComparator()
        javers.commit("author", new Offer(id: 1, price: new Price(cents: 100)))
        def commit = javers.commit("author", new Offer(id: 1, price: new Price(cents: 101)))

        when:
        def json = javers.jsonConverter.toJson(commit.changes[0])
        Change read = javers.jsonConverter.fromJson(json, Change)

        then:
        read.commitMetadata.get().id == commit.id
        read.snapshotVersionAfterChange == Optional.empty()
    }

    static Javers javersWithInconsistentPriceComparator() {
        JaversBuilder.javers()
                .registerCustomType(Price, new CustomPropertyComparator<Price, ValueChange>() {
                    Optional<ValueChange> compare(Price left, Price right, PropertyChangeMetadata metadata, Property property) {
                        left.cents == right.cents ? Optional.empty() : Optional.of(new ValueChange(metadata, left, right))
                    }

                    boolean equals(Price a, Price b) {
                        Math.abs(a.cents - b.cents) < 5
                    }

                    String toString(Price value) {
                        value.cents.toString()
                    }
                })
                .withInitialChanges(false)
                .build()
    }

    static class Price {
        int cents
    }

    static class Offer {
        @Id
        int id
        Price price
    }

    static class LabelOwner {
        @Id
        int id
        String text
    }
}
