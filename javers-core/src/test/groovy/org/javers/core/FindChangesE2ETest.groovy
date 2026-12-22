package org.javers.core

import org.javers.core.diff.Change
import org.javers.core.diff.changetype.NewObject
import org.javers.core.diff.changetype.PropertyChange
import org.javers.core.diff.changetype.ValueChange
import org.javers.core.examples.model.Address
import org.javers.core.examples.model.Employee
import org.javers.core.model.DummyAddress
import org.javers.core.model.SnapshotEntity
import org.javers.repository.jql.QueryBuilder
import spock.lang.Specification

class FindChangesE2ETest extends Specification {
    def javers = JaversBuilder.javers().withInitialChanges(false).build()

    def "should return changes as flat List"(){
      given:
      commitChanges()

      when:
      List<Change> changes = javers.findChanges(QueryBuilder.byClass(Employee).build())

      println (changes.prettyPrint())

      then:
      changes.getChangesByType(PropertyChange).size() == 8
    }

    def "should return changes grouped by commit"(){
        given:
        commitChanges()

        when:
        Changes changes = javers.findChanges(QueryBuilder.byClass(Employee).withChildValueObjects().build())

        println changes.prettyPrint()

        List<ChangesByCommit> changesByCommit = changes.groupByCommit()

        then:
        changesByCommit.size() == 4

        changesByCommit[0].commit.id.majorId == 4
        changesByCommit[0].get().size() == 4

        changesByCommit[1].commit.id.majorId == 3
        changesByCommit[1].get().size() == 2

        changesByCommit[2].commit.id.majorId == 2
        changesByCommit[2].get().size() == 4

        changesByCommit[3].commit.id.majorId == 1
        changesByCommit[3].get().size() == 2
    }

    def "should return changes grouped by commit and by entity object"(){
        given:
        commitChanges()

        when:
        Changes changes = javers.findChanges(QueryBuilder.byClass(Employee)
                .withChildValueObjects().build())

        println changes.prettyPrint()

        List<ChangesByCommit> changesByCommit = changes.groupByCommit()
        List<ChangesByObject> changesByObject = changesByCommit[0].groupByObject()

        then:
        changesByCommit.size() == 4

        changesByObject.size() == 1
        changesByObject[0].get().size() == 4
        changesByObject[0].globalId.value() == 'Employee/kaz'

        when:
        changesByObject = changesByCommit[1].groupByObject()

        then:
        changesByObject.size() == 1
        changesByObject[0].get().size() == 2
        changesByObject[0].globalId.value() == 'Employee/kaz'

        when:
        changesByObject = changesByCommit[2].groupByObject()

        then:
        changesByObject.size() == 2
        changesByObject[0].get().size() == 2
        changesByObject[1].get().size() == 2
        changesByObject.every { byObject -> byObject.get().every { it instanceof ValueChange } }
        changesByObject.collect{it.globalId.value()} as Set == ['Employee/kaz','Employee/stef'] as Set

        when:
        changesByObject = changesByCommit[3].groupByObject()

        then:
        changesByObject.size() == 2
        changesByObject.every { byObject -> byObject.get().every { it instanceof NewObject } }
        changesByObject.collect{it.globalId.value()} as Set == ['Employee/kaz','Employee/stef'] as Set
    }

    def "should return the version of the affected object's snapshot on each change"(){
        given:
        def javers = JaversBuilder.javers().build()
        def entity = new SnapshotEntity(id: 1, intProperty: 1, valueObjectRef: new DummyAddress(city: "London"))
        javers.commit("author", entity)       // entity v1, value object v1

        entity.intProperty = 2
        javers.commit("author", entity)       // entity v2

        entity.valueObjectRef.city = "Paris"
        javers.commit("author", entity)       // value object v2, entity unchanged

        javers.commitShallowDelete("author", entity) // entity v3, terminal

        when:
        Changes changes = javers.findChanges(QueryBuilder.byInstanceId(1, SnapshotEntity)
                .withChildValueObjects().build())
        println changes.prettyPrint()

        then:
        changes.collect { [it.commitMetadata.get().id.majorId, it.class.simpleName, it.affectedGlobalId.value(), it.snapshotVersionAfterChange.get()] } as Set == [
                [1, "NewObject",           "org.javers.core.model.SnapshotEntity/1", 1],
                [1, "InitialValueChange",  "org.javers.core.model.SnapshotEntity/1", 1],
                [1, "InitialValueChange",  "org.javers.core.model.SnapshotEntity/1#valueObjectRef", 1],
                [2, "ValueChange",         "org.javers.core.model.SnapshotEntity/1", 2],
                [3, "ValueChange",         "org.javers.core.model.SnapshotEntity/1#valueObjectRef", 2],
                [4, "ObjectRemoved",       "org.javers.core.model.SnapshotEntity/1", 3],
                [4, "TerminalValueChange", "org.javers.core.model.SnapshotEntity/1", 3]
        ] as Set
    }

    void commitChanges() {
        def kaz = new Employee(name: 'kaz', primaryAddress : new Address("one"), postalAddress: new Address("one"))
        def stef = new Employee(name: 'stef')
        kaz.addSubordinate(stef)

        javers.commit('author', kaz)

        kaz.salary = 1000
        kaz.age = 30
        stef.salary = 1500
        stef.age = 35
        javers.commit('author', kaz)

        kaz.salary = 1001
        kaz.age = 31
        javers.commit('author', kaz)

        kaz.salary = 1002
        kaz.primaryAddress = new Address("two")
        kaz.postalAddress = new Address("two")
        kaz.skills = ["skill A", "skill B"]

        javers.commit('author', kaz)
    }
}
