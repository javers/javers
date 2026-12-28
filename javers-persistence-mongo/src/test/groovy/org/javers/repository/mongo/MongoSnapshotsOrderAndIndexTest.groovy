package org.javers.repository.mongo

import com.mongodb.client.MongoDatabase
import com.mongodb.client.model.IndexOptions
import org.javers.core.CommitIdGenerator
import org.javers.core.FakeDateProvider
import org.javers.core.Javers
import org.javers.core.JaversBuilder
import org.javers.core.model.SnapshotEntity
import org.javers.repository.jql.QueryBuilder
import spock.lang.Unroll

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class MongoSnapshotsOrderAndIndexTest extends BaseMongoTest {

    static final DATE_INDEX_KEY = [(MongoSchemaManager.COMMIT_DATE_INSTANT): -1, _id: -1]

    def noon = ZonedDateTime.of(2024, 5, 1, 12, 0, 0, 0, ZoneId.of("UTC"))

    MongoDatabase db = mongoClient.getDatabase("order-" + UUID.randomUUID())

    Javers javersAt(ZonedDateTime time, CommitIdGenerator generator = CommitIdGenerator.SYNCHRONIZED_SEQUENCE,
                    MongoRepository repository = new MongoRepository(db)) {
        def dateProvider = new FakeDateProvider()
        dateProvider.set(time)
        JaversBuilder.javers()
                .withCommitIdGenerator(generator)
                .withDateTimeProvider(dateProvider)
                .registerJaversRepository(repository)
                .build()
    }

    List snapshotIds(Javers javers) {
        javers.findSnapshots(QueryBuilder.anyDomainObject().build()).collect { it.getPropertyValue("id") }
    }

    List commitDates(QueryBuilder query) {
        javersAt(noon).findSnapshots(query.build()).collect { it.commitMetadata.commitDateInstant }
    }

    List commitDatesInDb() {
        db.getCollection("jv_snapshots").find().sort(new org.bson.Document("_id", 1)).toList()
                .collect { it.commitMetadata.commitDateInstant }
    }

    void replaceCommitDateInDb(String commitDate) {
        db.getCollection("jv_snapshots").updateMany(new org.bson.Document(),
                new org.bson.Document('$set', new org.bson.Document(MongoSchemaManager.COMMIT_DATE_INSTANT, commitDate)))
    }

    def "should order snapshots by commit date, newest first, when commit date and commit id order differ, #generator"() {
        given:
        javersAt(noon, generator).commit("author", new SnapshotEntity(id: 1))
        javersAt(noon.minusHours(1), generator).commit("author", new SnapshotEntity(id: 2))
        javersAt(noon.plusHours(1), generator).commit("author", new SnapshotEntity(id: 3))

        expect:
        snapshotIds(javersAt(noon, generator)) == [3, 1, 2]

        where:
        generator << [CommitIdGenerator.SYNCHRONIZED_SEQUENCE, CommitIdGenerator.RANDOM]
    }

    def "should order snapshots committed in the same second by commit date, #generator"() {
        given:
        javersAt(noon, generator).commit("author", new SnapshotEntity(id: 1))
        javersAt(noon.plusNanos(500_000_000), generator).commit("author", new SnapshotEntity(id: 2))
        javersAt(noon.plusNanos(500_001_000), generator).commit("author", new SnapshotEntity(id: 3))

        expect:
        snapshotIds(javersAt(noon, generator)) == [3, 2, 1]

        where:
        generator << [CommitIdGenerator.SYNCHRONIZED_SEQUENCE, CommitIdGenerator.RANDOM]
    }

    def "should support both date formats: the old one, saved before 8.0, and the new one, with fixed 9 fraction digits"() {
        given:
        def oldFormat = "2024-05-01T12:00:00Z"
        def newFormat = "2024-05-01T12:00:01.500000000Z"
        def oldDate = Instant.parse(oldFormat)
        def newDate = Instant.parse(newFormat)

        javersAt(noon).commit("author", new SnapshotEntity(id: 1))
        replaceCommitDateInDb(oldFormat)
        javersAt(noon.plusNanos(1_500_000_000)).commit("author", new SnapshotEntity(id: 2))

        expect: "both formats in one collection"
        commitDatesInDb() == [oldFormat, newFormat]

        and: "read in the right order, with the right dates"
        commitDates(QueryBuilder.anyDomainObject()) == [newDate, oldDate]

        and: "found by date"
        commitDates(QueryBuilder.anyDomainObject().fromInstant(oldDate)) == [newDate, oldDate]
        commitDates(QueryBuilder.anyDomainObject().fromInstant(newDate)) == [newDate]
        commitDates(QueryBuilder.anyDomainObject().toInstant(oldDate)) == [oldDate]
        commitDates(QueryBuilder.anyDomainObject().toInstant(newDate)) == [newDate, oldDate]
    }

    def "should return snapshots without commit date instant last, the most recently inserted first"() {
        given:
        def javers = javersAt(noon)
        (1..4).each { javers.commit("author", new SnapshotEntity(id: it)) }
        db.getCollection("jv_snapshots").updateMany(
                new org.bson.Document("commitMetadata.id", new org.bson.Document('$gte', 3.0)),
                new org.bson.Document('$unset', new org.bson.Document(MongoSchemaManager.COMMIT_DATE_INSTANT, "")))

        expect:
        snapshotIds(javers) == [2, 1, 4, 3]
    }

    def "should compare a committed object with its latest version by commit id, also when the server clock was set back"() {
        given:
        javersAt(noon).commit("author", new SnapshotEntity(id: 1, intProperty: 1))
        javersAt(noon.minusDays(1)).commit("author", new SnapshotEntity(id: 1, intProperty: 2))

        when:
        def commit = javersAt(noon, CommitIdGenerator.SYNCHRONIZED_SEQUENCE, new MongoRepository(db, 0))
                .commit("author", new SnapshotEntity(id: 1, intProperty: 2))

        then:
        commit.snapshots.empty
    }

    def "should create the index on commit date and id on start"() {
        when:
        javersAt(noon)

        then:
        db.getCollection("jv_snapshots").listIndexes().toList().any { it.get("key") == new org.bson.Document(DATE_INDEX_KEY) }
    }

    def "should start and keep the user's index when the index on commit date and id already exists under another name"() {
        given:
        db.getCollection("jv_snapshots").createIndex(
                new org.bson.Document(DATE_INDEX_KEY), new IndexOptions().name("users_own_index"))

        when:
        javersAt(noon)

        then:
        def indexNames = db.getCollection("jv_snapshots").listIndexes().toList()
                .findAll { it.get("key") == new org.bson.Document(DATE_INDEX_KEY) }*.get("name")
        indexNames == ["users_own_index"]
    }

    @Unroll
    def "should start and keep the user's index when a #kind index on commit date and id already exists under the default name"() {
        given:
        def snapshots = db.getCollection("jv_snapshots")
        snapshots.createIndex(new org.bson.Document(DATE_INDEX_KEY), options)
        def indexBefore = snapshots.listIndexes().toList().find { it.get("key") == new org.bson.Document(DATE_INDEX_KEY) }

        when:
        def javers = javersAt(noon)
        javers.commit("author", new SnapshotEntity(id: 1))
        javersAt(noon.plusHours(1)).commit("author", new SnapshotEntity(id: 2))

        then:
        snapshots.listIndexes().toList().findAll { it.get("key") == new org.bson.Document(DATE_INDEX_KEY) } == [indexBefore]
        snapshotIds(javers) == [2, 1]

        where:
        kind      | options
        "sparse"  | new IndexOptions().sparse(true)
        "unique"  | new IndexOptions().unique(true)
        "partial" | new IndexOptions().partialFilterExpression(new org.bson.Document("version", 1))
    }
}
