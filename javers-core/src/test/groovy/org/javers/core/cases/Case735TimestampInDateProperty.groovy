package org.javers.core.cases

import org.javers.core.JaversBuilder
import org.javers.core.metamodel.annotation.Id
import org.javers.repository.jql.QueryBuilder
import spock.lang.Specification

import java.sql.Timestamp

/**
 * see https://github.com/javers/javers/issues/735
 *
 * Date.equals(Timestamp) can be true when Timestamp.equals(Date) is always false,
 * so the order in which two states are compared matters.
 */
class Case735TimestampInDateProperty extends Specification {

    static class House {
        @Id
        int id
        String name
        Date built
        List<Date> inspections
    }

    def javers = JaversBuilder.javers().build()

    def "should not mark a Date property as changed when the same Timestamp is committed again"() {
        given:
        def built = Timestamp.valueOf(text)
        javers.commit("author", new House(id: 1, name: "house1", built: built, inspections: [built]))

        when:
        def commit = javers.commit("author", new House(id: 1, name: "house2", built: built, inspections: [built]))

        then:
        commit.changes.collect { it.propertyName } == ["name"]
        commit.snapshots.size() == 1
        commit.snapshots[0].changed == ["name"]

        javers.findSnapshots(QueryBuilder.byInstanceId(1, House).build())[0].changed == ["name"]
        javers.findSnapshots(QueryBuilder.byInstanceId(1, House).withChangedProperty("built").build())
                .collect { it.version } == [1]

        where:
        text << ["2018-11-08 10:15:30", "2018-11-08 10:15:30.123", "2018-11-08 10:15:30.123456789"]
    }

    def "should mark a Date property as changed when another Timestamp is committed"() {
        given:
        javers.commit("author", new House(id: 1, built: Timestamp.valueOf("2018-11-08 10:15:30.123")))

        when:
        def commit = javers.commit("author", new House(id: 1, built: Timestamp.valueOf("2018-11-08 10:15:30.124")))

        then:
        commit.changes.collect { it.propertyName } == ["built"]
        commit.snapshots[0].changed == ["built"]
    }
}
