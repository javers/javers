package org.javers.core.cases

import org.javers.core.Javers
import org.javers.core.JaversBuilder
import org.javers.core.diff.changetype.ValueChange
import org.javers.core.metamodel.annotation.Id
import org.javers.repository.jql.QueryBuilder
import spock.lang.Specification

import java.time.ZoneId

/**
 * ZoneId.of() returns the package-private ZoneRegion class, which Gson cannot serialize
 * reflectively on Java 16+ (InaccessibleObjectException).
 */
class Case1202ZoneIdSerializationTest extends Specification {

    static class Profile {
        @Id
        int id
        String name
        ZoneId zone
    }

    def "should commit and serialize entity with ZoneId property"() {
        given:
        Javers javers = JaversBuilder.javers().build()
        ZoneId zone = ZoneId.of("Europe/Paris")
        assert zone.class.name == "java.time.ZoneRegion"
        Profile profile = new Profile(id: 1, name: "a", zone: zone)

        when:
        javers.commit("author", profile)

        then:
        noExceptionThrown()

        when:
        def snapshots = javers.findSnapshots(QueryBuilder.byInstanceId(1, Profile).build())
        def snapshotJson = javers.jsonConverter.toJson(snapshots[0])

        then:
        snapshots.size() == 1
        snapshots[0].getPropertyValue("zone") == zone
        snapshotJson =~ /"zone"\s*:\s*"Europe\/Paris"/

        when:
        profile.name = "b"
        profile.zone = ZoneId.of("America/New_York")
        javers.commit("author", profile)
        def changes = javers.findChanges(QueryBuilder.byInstanceId(1, Profile).build())
        def changesJson = javers.jsonConverter.toJson(changes)
        def valueChanges = changes.findAll { it.getClass() == ValueChange }

        then:
        valueChanges*.propertyName == ["name", "zone"]
        valueChanges*.left*.toString() == ["a", "Europe/Paris"]
        valueChanges*.right*.toString() == ["b", "America/New_York"]
        changesJson.contains('America/New_York')
        changesJson.contains('Europe/Paris')
    }

    def "should serialize and deserialize ZoneId and its implementations as string"() {
        given:
        def jsonConverter = JaversBuilder.javers().build().jsonConverter

        expect:
        jsonConverter.toJson(zone) == '"' + expected + '"'
        jsonConverter.fromJson('"' + expected + '"', ZoneId) == zone
        jsonConverter.fromJson('"' + expected + '"', ZoneId).class == zone.class

        where:
        zone                                | expected
        ZoneId.of("Europe/Paris")           | "Europe/Paris"
        ZoneId.of("UTC")                    | "UTC"
        ZoneId.of("Z")                      | "Z"
        ZoneId.of("+05:00")                 | "+05:00"
        ZoneId.of("America/Argentina/Buenos_Aires") | "America/Argentina/Buenos_Aires"
    }
}
