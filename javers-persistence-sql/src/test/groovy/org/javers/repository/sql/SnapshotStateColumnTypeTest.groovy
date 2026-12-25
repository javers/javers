package org.javers.repository.sql

import groovy.sql.Sql
import org.javers.core.Javers
import org.javers.core.JaversBuilder
import org.javers.core.model.SnapshotEntity
import spock.lang.Specification
import spock.lang.Unroll

import java.sql.Connection
import java.sql.DriverManager

class SnapshotStateColumnTypeTest extends Specification {

    Connection connection = DriverManager.getConnection("jdbc:h2:mem:")

    def cleanup() {
        connection.close()
    }

    def "should create the state column with the configured type and store big snapshots in it"() {
        given:
        def javers = buildJavers { it.withSnapshotStateColumnType("CLOB") }
        def bigText = "x" * 100_000

        when:
        javers.commit("author", new SnapshotEntity(id: 1, mapOfPrimitives: [(bigText): 1]))

        then:
        columnType("state") == "CHARACTER LARGE OBJECT"
        columnType("changed_properties") == "CHARACTER VARYING"
        javers.getLatestSnapshot(1, SnapshotEntity).get().getPropertyValue("mapOfPrimitives") == [(bigText): 1]
    }

    @Unroll
    def "should create the state column with the default text type when configured type is #description"() {
        when:
        buildJavers(configure)

        then:
        columnType("state") == "CHARACTER VARYING"

        where:
        description | configure
        "not set"   | { it }
        "null"      | { it.withSnapshotStateColumnType(null) }
        "empty"     | { it.withSnapshotStateColumnType("") }
    }

    def "should not alter the state column of an existing snapshot table"() {
        given:
        buildJavers { it }

        when:
        buildJavers { it.withSnapshotStateColumnType("CLOB") }

        then:
        columnType("state") == "CHARACTER VARYING"
    }

    private Javers buildJavers(Closure<SqlRepositoryBuilder> configure) {
        def builder = SqlRepositoryBuilder.sqlRepository()
                .withConnectionProvider({ connection } as ConnectionProvider)
                .withDialect(DialectName.H2)
        JaversBuilder.javers().registerJaversRepository(configure(builder).build()).build()
    }

    private String columnType(String column) {
        new Sql(connection).firstRow("""select data_type from information_schema.columns
                                        where lower(table_name) = 'jv_snapshot' and lower(column_name) = ?""", [column]).data_type
    }
}
