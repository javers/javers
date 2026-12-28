package org.javers.repository.sql.schema

import groovy.sql.Sql
import org.javers.core.JaversBuilder
import org.javers.core.model.SnapshotEntity
import org.javers.repository.jql.QueryBuilder
import org.javers.repository.sql.ConnectionProvider
import org.javers.repository.sql.DialectName
import org.javers.repository.sql.SqlRepositoryBuilder
import spock.lang.AutoCleanup
import spock.lang.Specification
import spock.lang.Unroll

import java.sql.Connection
import java.sql.DriverManager

class JaversSchemaManagerTest extends Specification {

    @AutoCleanup
    Connection connection = DriverManager.getConnection("jdbc:h2:mem:")

    def setup() {
        useSchema("app")
    }

    def "should find existing tables in the current schema of the connection when sqlSchema is not set"() {
        given: "tables created in a non-public schema on the first start"
        buildJavers().commit("author", new SnapshotEntity(id: 1))

        when: "JaVers starts again"
        def javers = buildJavers()

        then:
        tableSchemas() == ["APP"]
        javers.findSnapshots(QueryBuilder.byInstanceId(1, SnapshotEntity).build()).size() == 1
    }

    def "should create tables in the current schema of the connection when they exist only in another schema"() {
        given:
        buildJavers()

        when:
        useSchema("other")
        buildJavers()

        then:
        tableSchemas() == ["APP", "OTHER"]
    }

    @Unroll
    def "should create the state column with the default type when snapshotStateColumnType is '#type'"() {
        when:
        buildJavers(type)

        then:
        stateColumnType() == "CHARACTER VARYING"

        where:
        type << [null, "", "  "]
    }

    private void useSchema(String schema) {
        new Sql(connection).execute("create schema " + schema)
        new Sql(connection).execute("set schema " + schema)
    }

    private buildJavers(String snapshotStateColumnType = null) {
        def repository = SqlRepositoryBuilder.sqlRepository()
                .withConnectionProvider({ connection } as ConnectionProvider)
                .withDialect(DialectName.H2)
                .withSnapshotStateColumnType(snapshotStateColumnType)
                .build()

        JaversBuilder.javers().registerJaversRepository(repository).build()
    }

    private List<String> tableSchemas() {
        new Sql(connection)
                .rows("select table_schema from information_schema.tables where table_name = 'JV_COMMIT' order by 1")
                .collect { it.table_schema }
    }

    private String stateColumnType() {
        new Sql(connection)
                .firstRow("select data_type from information_schema.columns where table_name = 'JV_SNAPSHOT' and column_name = 'STATE'")
                .data_type
    }
}
