package org.javers.repository.mongo

import com.mongodb.MongoClientSettings
import com.mongodb.client.FindIterable
import com.mongodb.client.MongoCollection
import com.mongodb.client.MongoCursor
import com.mongodb.client.MongoDatabase
import org.bson.BsonArray
import org.bson.BsonDocument
import org.bson.BsonRegularExpression
import org.bson.Document
import org.bson.conversions.Bson
import org.javers.core.JaversBuilder
import org.javers.repository.api.QueryParamsBuilder
import spock.lang.Specification

class MongoRepositoryExcludedAuthorsTest extends Specification {

    def "should add case-insensitive exact-match \$nin regex filter for excludedAuthorsIgnoreCase"() {
        given:
        MongoCollection<Document> snapshotsCollection = Mock()
        MongoDatabase mongoDatabase = Mock()
        mongoDatabase.getCollection("jv_snapshots") >> snapshotsCollection
        FindIterable<Document> findIterable = Mock()
        MongoCursor<Document> cursor = Mock()
        cursor.hasNext() >> false
        findIterable.sort(_) >> findIterable
        findIterable.limit(_) >> findIterable
        findIterable.skip(_) >> findIterable
        findIterable.iterator() >> cursor

        Bson capturedFilter = null
        snapshotsCollection.find(_ as Bson) >> { Bson filter ->
            capturedFilter = filter
            findIterable
        }

        MongoRepository repo = new MongoRepository(mongoDatabase,
                MongoRepositoryConfigurationBuilder.mongoRepositoryConfiguration()
                        .withSchemaManagementEnabled(false)
                        .build())
        JaversBuilder.javers().registerJaversRepository(repo).build()

        def params = QueryParamsBuilder.withLimit(10)
                .excludeAuthorsIgnoreCase(["Unauthenticated", "bot+1.job"])
                .build()

        when:
        repo.getSnapshots(params)

        then:
        capturedFilter != null
        BsonDocument rendered = capturedFilter.toBsonDocument(Document, MongoClientSettings.getDefaultCodecRegistry())
        BsonArray andClauses = rendered.getArray('$and')
        BsonDocument ninClause = andClauses.get(1).asDocument()
        BsonArray ninValues = ninClause.getDocument("commitMetadata.author").getArray('$nin')
        ninValues.size() == 2
        ninValues.get(0).asRegularExpression() == new BsonRegularExpression('^Unauthenticated$', 'i')
        ninValues.get(1).asRegularExpression() == new BsonRegularExpression('^bot\\+1\\.job$', 'i')
    }

    def "should not add \$nin filter when excludedAuthorsIgnoreCase is empty"() {
        given:
        MongoCollection<Document> snapshotsCollection = Mock()
        MongoDatabase mongoDatabase = Mock()
        mongoDatabase.getCollection("jv_snapshots") >> snapshotsCollection
        FindIterable<Document> findIterable = Mock()
        MongoCursor<Document> cursor = Mock()
        cursor.hasNext() >> false
        findIterable.sort(_) >> findIterable
        findIterable.limit(_) >> findIterable
        findIterable.skip(_) >> findIterable
        findIterable.iterator() >> cursor

        Bson capturedFilter = null
        snapshotsCollection.find(_ as Bson) >> { Bson filter ->
            capturedFilter = filter
            findIterable
        }

        MongoRepository repo = new MongoRepository(mongoDatabase,
                MongoRepositoryConfigurationBuilder.mongoRepositoryConfiguration()
                        .withSchemaManagementEnabled(false)
                        .build())
        JaversBuilder.javers().registerJaversRepository(repo).build()

        def params = QueryParamsBuilder.withLimit(10)
                .excludeAuthorsIgnoreCase([])
                .build()

        when:
        repo.getSnapshots(params)

        then:
        capturedFilter != null
        BsonDocument rendered = capturedFilter.toBsonDocument(Document, MongoClientSettings.getDefaultCodecRegistry())
        !rendered.toJson().contains('$nin')
    }
}
