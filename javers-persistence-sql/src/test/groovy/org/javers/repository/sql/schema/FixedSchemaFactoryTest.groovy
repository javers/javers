package org.javers.repository.sql.schema

import org.javers.repository.sql.DialectName
import org.javers.repository.sql.SqlRepositoryConfiguration
import spock.lang.Specification
import spock.lang.Unroll

class FixedSchemaFactoryTest extends Specification {

    @Unroll
    def "should create #dialect snapshot table with state #expectedType when configured type is #configuredType"() {
        when:
        def ddl = snapshotTableDdl(dialect, configuredType)

        then:
        ddl =~ /\bstate ${java.util.regex.Pattern.quote(expectedType)}\s*,/
        ddl =~ /\bchanged_properties ${java.util.regex.Pattern.quote(defaultType)}\s*,/

        where:
        dialect              | configuredType | expectedType   | defaultType
        DialectName.MYSQL    | "LONGTEXT"     | "LONGTEXT"     | "TEXT"
        DialectName.MYSQL    | "MEDIUMTEXT"   | "MEDIUMTEXT"   | "TEXT"
        DialectName.MYSQL    | null           | "TEXT"         | "TEXT"
        DialectName.POSTGRES | null           | "TEXT"         | "TEXT"
        DialectName.H2       | null           | "TEXT"         | "TEXT"
        DialectName.ORACLE   | null           | "CLOB"         | "CLOB"
        DialectName.MSSQL    | null           | "VARCHAR(MAX)" | "VARCHAR(MAX)"
    }

    private String snapshotTableDdl(DialectName dialectName, String stateColumnType) {
        def configuration = new SqlRepositoryConfiguration(false, true, null, true,
                null, null, null, null, null, null, null, stateColumnType)
        def dialect = dialectName.polyDialect
        def factory = new FixedSchemaFactory(dialect, new TableNameProvider(configuration), configuration)

        def snapshotSchema = factory.allTablesSchema(dialect).find { it.left() == "jv_snapshot" }.right()
        snapshotSchema.entities.find { it.name == "jv_snapshot" }.ddl()
    }
}
