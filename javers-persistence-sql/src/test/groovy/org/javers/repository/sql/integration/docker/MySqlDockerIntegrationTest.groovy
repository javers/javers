package org.javers.repository.sql.integration.docker

import org.javers.core.JaversBuilder
import org.javers.core.model.SnapshotEntity
import org.javers.repository.sql.ConnectionProvider
import org.javers.repository.sql.DialectName
import org.javers.repository.sql.JaversSqlRepositoryE2ETest
import org.javers.repository.sql.SqlRepositoryBuilder
import org.testcontainers.containers.MySQLContainer
import org.testcontainers.spock.Testcontainers
import spock.lang.Shared

import java.sql.Connection
import java.sql.DriverManager

@Testcontainers
class MySqlDockerIntegrationTest extends JaversSqlRepositoryE2ETest {

    @Shared
    public MySQLContainer mysql = new MySQLContainer("mysql:8.4")

    Connection createConnection() {
       String url = mysql.jdbcUrl
       String user = mysql.username
       String pass = mysql.password

       DriverManager.getConnection(url, user, pass)
    }

    DialectName getDialect() {
        DialectName.MYSQL
    }

    String getSchema() {
        return null
    }

    def "should store snapshots bigger than 64 KB when state column type is LONGTEXT"() {
        given:
        def repository = SqlRepositoryBuilder.sqlRepository()
                .withConnectionProvider({ getConnection() } as ConnectionProvider)
                .withDialect(getDialect())
                .withGlobalIdTableName("long_global_id")
                .withCommitTableName("long_commit")
                .withSnapshotTableName("long_snapshot")
                .withCommitPropertyTableName("long_commit_property")
                .withSnapshotStateColumnType("LONGTEXT")
                .build()
        def javers = JaversBuilder.javers().registerJaversRepository(repository).build()
        def bigText = "x" * 100_000

        when:
        javers.commit("author", new SnapshotEntity(id: 1, mapOfPrimitives: [(bigText): 1]))

        then:
        javers.getLatestSnapshot(1, SnapshotEntity).get().getPropertyValue("mapOfPrimitives") == [(bigText): 1]
    }
}
