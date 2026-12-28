package org.javers.repository.sql

import groovy.sql.Sql

/**
 * MySQL specific tests
 */
abstract class MySqlRepositoryE2ETest extends JaversSqlRepositoryE2ETest {

    @Override
    DialectName getDialect() {
        DialectName.MYSQL
    }

    @Override
    String getSchema() {
        return null
    }

    def "should create the snapshot table with the given state column type"() {
        given:
        SqlRepositoryBuilder.sqlRepository()
                .withConnectionProvider({ getConnection() } as ConnectionProvider)
                .withDialect(getDialect())
                .withSnapshotTableName("long_snapshot")
                .withSnapshotStateColumnType("LONGTEXT")
                .build()
                .ensureSchema()

        when:
        def column = new Sql(getConnection()).firstRow("""select data_type as type from information_schema.columns
                                                          where table_schema = database() and table_name = 'long_snapshot' and column_name = 'state'""")

        then:
        column.type == "longtext"
    }
}
