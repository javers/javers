package org.javers.core.metamodel.object

import org.javers.core.Javers
import org.javers.core.JaversBuilder
import org.javers.core.metamodel.annotation.DisplayName
import org.javers.core.metamodel.annotation.Id
import org.javers.core.metamodel.annotation.TypeName
import org.javers.core.model.DummyAddress
import org.javers.core.model.SnapshotEntity
import org.javers.repository.jql.QueryBuilder
import spock.lang.Specification
import spock.lang.Unroll

class CdoSnapshotDisplayNameTest extends Specification {

    Javers javers = JaversBuilder.javers().build()

    static class Employee {
        @Id Long id
        String firstName
        int age
        String lastName
    }

    def "should build display name from values of display name properties joined with a space"() {
        given:
        javers.commit("author", new Employee(id: 1, firstName: "Anna", age: 30, lastName: "Kowalska"))

        when:
        def snapshot = javers.getLatestSnapshot(1, Employee).get()

        then:
        snapshot.getDisplayName() == "Anna Kowalska"
    }

    @Unroll
    def "should skip null and blank values in display name"() {
        given:
        javers.commit("author", new Employee(id: 1, firstName: firstName, lastName: lastName))

        when:
        def snapshot = javers.getLatestSnapshot(1, Employee).get()

        then:
        snapshot.getDisplayName() == expected

        where:
        firstName | lastName   || expected
        null      | "Kowalska" || "Kowalska"
        "  "      | "Kowalska" || "Kowalska"
        "Anna"    | ""         || "Anna"
    }

    def "should return display name as it was at the version of the snapshot"() {
        given:
        def anna = new Employee(id: 1, firstName: "Anna", lastName: "Kowalska")
        javers.commit("author", anna)
        anna.lastName = "Nowak"
        javers.commit("author", anna)

        when:
        def snapshots = javers.findSnapshots(QueryBuilder.byInstanceId(1, Employee).build())

        then:
        snapshots.collectEntries { [(it.version): it.getDisplayName()] } ==
                [1L: "Anna Kowalska", 2L: "Anna Nowak"]
    }

    static class Ticket {
        @Id Long id
        @DisplayName Integer number
    }

    def "should build display name from a non-String property value"() {
        given:
        javers.commit("author", new Ticket(id: 1, number: 42))

        when:
        def snapshot = javers.getLatestSnapshot(1, Ticket).get()

        then:
        snapshot.getDisplayName() == "42"
    }

    static class Sensor {
        @Id Long id
        int reading
    }

    def "should fall back to type name without package and Id when Entity has no display name properties"() {
        given:
        javers.commit("author", new Sensor(id: 1, reading: 5))

        when:
        def snapshot = javers.getLatestSnapshot(1, Sensor).get()

        then:
        snapshot.getDisplayName() == "Sensor 1"
    }

    @TypeName("Gauge")
    static class NamedSensor {
        @Id Long id
        int reading
    }

    def "should fall back to @TypeName and Id when Entity has no display name properties"() {
        given:
        javers.commit("author", new NamedSensor(id: 7, reading: 5))

        when:
        def snapshot = javers.getLatestSnapshot(7, NamedSensor).get()

        then:
        snapshot.getDisplayName() == "Gauge 7"
    }

    static class Flight {
        @Id String carrier
        @Id Integer number
        int seats
    }

    def "should fall back to comma separated values of composite Id"() {
        given:
        javers.commit("author", new Flight(carrier: "LO", number: 281, seats: 180))

        when:
        def snapshot = javers.findSnapshots(QueryBuilder.byClass(Flight).build())[0]

        then:
        snapshot.getDisplayName() == "Flight LO,281"
    }

    def "should fall back to type name without package and Id when all display name values are null"() {
        given:
        javers.commit("author", new Employee(id: 1))

        when:
        def snapshot = javers.getLatestSnapshot(1, Employee).get()

        then:
        snapshot.getDisplayName() == "Employee 1"
    }

    def "should fall back to type name without package and Id in a terminal snapshot even if displayName property exists"() {
        given:
        def anna = new Employee(id: 1, firstName: "Anna", lastName: "Kowalska")
        javers.commit("author", anna)
        javers.commitShallowDelete("author", anna)

        when:
        def snapshot = javers.getLatestSnapshot(1, Employee).get()

        then:
        snapshot.isTerminal()
        snapshot.getDisplayName() == "Employee 1"
    }

    def "should fall back to empty display name for a ValueObject"() {
        given:
        javers.commit("author", new SnapshotEntity(id: 1, valueObjectRef: new DummyAddress(city: "Warsaw")))

        when:
        def snapshot = javers.findSnapshots(QueryBuilder.byValueObjectId(1, SnapshotEntity, "valueObjectRef").build())[0]

        then:
        snapshot.isValueObject()
        snapshot.getDisplayName() == ""
    }
}
