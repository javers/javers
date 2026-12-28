package org.javers.spring.sql

import groovy.sql.Sql
import org.javers.core.CommitIdGenerator
import org.javers.core.Javers
import org.javers.core.MappingStyle
import org.javers.core.diff.ListCompareAlgorithm
import org.javers.repository.sql.DialectName
import org.javers.spring.auditable.AuthorProvider
import org.javers.spring.auditable.SpringSecurityAuthorProvider
import org.javers.spring.boot.sql.JaversSqlProperties
import org.javers.spring.boot.TestApplication
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import spock.lang.Specification

import javax.sql.DataSource

/**
 * @author pawelszymczyk
 */
@SpringBootTest(classes = [TestApplication])
@ActiveProfiles("test")
class JaversSqlAutoConfigurationTest extends Specification {

    @Autowired Javers javers

    @Autowired
    DialectName dialectName

    @Autowired
    JaversSqlProperties javersProperties

    @Autowired
    AuthorProvider provider

    @Autowired
    DataSource dataSource

    def "should read configuration from yml" () {
        expect:
        javers.coreConfiguration.listCompareAlgorithm == ListCompareAlgorithm.LEVENSHTEIN_DISTANCE
        javers.coreConfiguration.mappingStyle == MappingStyle.BEAN
       !javers.coreConfiguration.initialChanges
       !javers.coreConfiguration.terminalChanges
       !javers.coreConfiguration.prettyPrint
        javers.coreConfiguration.commitIdGenerator == CommitIdGenerator.RANDOM
       !javers.coreConfiguration.usePrimitiveDefaults

        javersProperties.isTypeSafeValues()
        javersProperties.packagesToScan == "my.company.domain.person, my.company.domain.finance"
       !javersProperties.auditableAspectEnabled
       !javersProperties.springDataAuditableRepositoryAspectEnabled
        javersProperties.prettyPrintDateFormats.localDateTime == "dd-mm-yyyy"
        javersProperties.prettyPrintDateFormats.zonedDateTime == "dd-mm-yyyy HH mm ss Z"
        javersProperties.prettyPrintDateFormats.localDate == "dd-mm-yyyy"
        javersProperties.prettyPrintDateFormats.localTime == "HH mm ss"

        dialectName == DialectName.H2
        javersProperties.sqlSchema == "test"
        javersProperties.sqlSchemaManagementEnabled
        javersProperties.sqlGlobalIdCacheDisabled
        !javersProperties.sqlSequenceAllocationEnabled
        javersProperties.objectAccessHook == "org.javers.spring.boot.DummySqlObjectAccessHook"
        javersProperties.sqlGlobalIdTableName == "cust_jv_global_id"
        javersProperties.sqlCommitTableName == "cust_jv_commit"
        javersProperties.sqlSnapshotTableName == "cust_jv_snapshot"
        javersProperties.sqlCommitPropertyTableName == "cust_jv_commit_property"
        javersProperties.sqlGlobalIdSequenceName == "cust_jv_global_id_pk_seq"
        javersProperties.sqlCommitSequenceName == "cust_jv_commit_pk_seq"
        javersProperties.sqlSnapshotSequenceName == "cust_jv_snapshot_pk_seq"
        javersProperties.sqlSnapshotStateColumnType == "VARCHAR(200000)"
    }

    def "should create the snapshot table with the state column type from yml" () {
        when:
        def column = new Sql(dataSource).firstRow("""select data_type, character_maximum_length from information_schema.columns
                                                     where lower(table_name) = 'cust_jv_snapshot' and lower(column_name) = 'state'""")

        then:
        column.data_type == "CHARACTER VARYING"
        column.character_maximum_length == 200_000
    }

    def "shouldHaveSpringSecurityAuthorProviderWhenSpringSecurityOnClasspath" () {
        expect:
        provider instanceof SpringSecurityAuthorProvider
    }
}
