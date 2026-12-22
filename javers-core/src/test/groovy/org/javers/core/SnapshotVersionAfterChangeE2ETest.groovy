package org.javers.core

import org.javers.core.diff.Change
import org.javers.core.diff.changetype.ObjectRemoved
import org.javers.core.diff.changetype.TerminalValueChange
import org.javers.core.diff.changetype.ValueChange
import org.javers.core.metamodel.object.InstanceId
import org.javers.core.metamodel.object.ValueObjectId
import org.javers.core.model.DummyAddress
import org.javers.core.model.SnapshotEntity
import org.javers.repository.jql.QueryBuilder
import spock.lang.Specification

import static org.javers.repository.jql.InstanceIdDTO.instanceId

/**
 * {@link Change#getSnapshotVersionAfterChange()}
 */
class SnapshotVersionAfterChangeE2ETest extends Specification {
    def javers = JaversBuilder.javers().build()

    def "should set the version on changes from commit()"() {
        given:
        def entity = new SnapshotEntity(id: 1, intProperty: 1, valueObjectRef: new DummyAddress(city: "London"))

        when:
        def created = javers.commit("author", entity)

        entity.intProperty = 2
        def entityUpdated = javers.commit("author", entity)

        entity.valueObjectRef.city = "Paris"
        def valueObjectUpdated = javers.commit("author", entity)

        then:
        created.changes.size() == 3
        created.changes.every { it.snapshotVersionAfterChange.get() == 1 }

        entityUpdated.changes.size() == 1
        entityUpdated.changes[0].affectedGlobalId instanceof InstanceId
        entityUpdated.changes[0].snapshotVersionAfterChange.get() == 2

        valueObjectUpdated.changes.size() == 1
        valueObjectUpdated.changes[0].affectedGlobalId instanceof ValueObjectId
        valueObjectUpdated.changes[0].snapshotVersionAfterChange.get() == 2
    }

    def "should set the version when the same Entity is twice in the committed graph, as separate instances"() {
        given:
        def entity = new SnapshotEntity(id: 1,
                listOfEntities: [new SnapshotEntity(id: 2, intProperty: 5)],
                setOfEntities: [new SnapshotEntity(id: 2, intProperty: 5)] as Set)

        when:
        def commit = javers.commit("author", entity)

        then:
        def changesOfTwo = commit.changes.findAll { it.affectedLocalId == 2 }
        changesOfTwo.size() > 0
        changesOfTwo.every { it.snapshotVersionAfterChange.get() == 1 }
    }

    def "should set the terminal version on ObjectRemoved from #deleteMethod"() {
        given:
        def entity = new SnapshotEntity(id: 1, intProperty: 1, valueObjectRef: new DummyAddress(city: "London"))
        javers.commit("author", entity)
        entity.intProperty = 2
        javers.commit("author", entity)

        when:
        def commit = delete(javers)

        then:
        commit.changes.size() == 1
        commit.changes[0] instanceof ObjectRemoved
        commit.changes[0].snapshotVersionAfterChange.get() == 3

        where:
        deleteMethod                | delete
        "commitShallowDeleteById"   | { Javers j -> j.commitShallowDeleteById("author", instanceId(1, SnapshotEntity)) }
        "commitAggregateDeleteById" | { Javers j -> j.commitAggregateDeleteById("author", instanceId(1, SnapshotEntity)) }
    }

    def "should give the same versions from commit() and findChanges()"() {
        given:
        def entity = new SnapshotEntity(id: 1, intProperty: 1, valueObjectRef: new DummyAddress(city: "London"))
        def commits = []
        commits << javers.commit("author", entity)
        entity.intProperty = 2
        commits << javers.commit("author", entity)
        entity.valueObjectRef.city = "Paris"
        commits << javers.commit("author", entity)
        commits << javers.commitShallowDelete("author", entity)

        when:
        def found = javers.findChanges(QueryBuilder.byInstanceId(1, SnapshotEntity).withChildValueObjects().build())

        then:
        def fromCommits = commits.collectMany { it.changes }
        found.findAll { !(it instanceof TerminalValueChange) }.size() == fromCommits.size()
        fromCommits.every { c ->
            def f = found.find { it.commitMetadata == c.commitMetadata && it.class == c.class && it.affectedGlobalId == c.affectedGlobalId }
            f.snapshotVersionAfterChange == c.snapshotVersionAfterChange
        }
    }

    def "should have no version on changes from compare()"() {
        when:
        def diff = javers.compare(new SnapshotEntity(id: 1, intProperty: 1), new SnapshotEntity(id: 1, intProperty: 2))

        then:
        diff.changes.size() == 1
        diff.changes[0].snapshotVersionAfterChange == Optional.empty()
    }

    def "should keep the version in the Change JSON"() {
        given:
        def entity = new SnapshotEntity(id: 1, intProperty: 1)
        javers.commit("author", entity)
        entity.intProperty = 2
        javers.commit("author", entity)
        Change change = javers.findChanges(QueryBuilder.byInstanceId(1, SnapshotEntity).build())
                .find { it instanceof ValueChange }

        when:
        def json = javers.jsonConverter.toJson(change)
        Change read = javers.jsonConverter.fromJson(json, Change)

        then:
        read.snapshotVersionAfterChange == Optional.of(2L)
    }
}
