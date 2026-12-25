package org.javers.spring.boot.sql;

import org.javers.hibernate.integration.HibernateUnproxyObjectAccessHook;
import org.javers.spring.JaversSpringProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "javers")
public class JaversSqlProperties extends JaversSpringProperties {
    private static final String DEFAULT_OBJECT_ACCESS_HOOK = HibernateUnproxyObjectAccessHook.class.getName();
    private boolean sqlSchemaManagementEnabled = true;
    private boolean sqlGlobalIdCacheDisabled = false;
    private boolean sqlSequenceAllocationEnabled = true;
    private String sqlSchema;
    private String sqlGlobalIdTableName;
    private String sqlCommitTableName;
    private String sqlSnapshotTableName;
    private String sqlCommitPropertyTableName;
    private String sqlGlobalIdSequenceName;
    private String sqlCommitSequenceName;
    private String sqlSnapshotSequenceName;

    /**
     * SQL type of the state column, used when JaVers creates the snapshot table, for example LONGTEXT on MySQL.
     * It has to be a character type (on Oracle, a CLOB type).
     * An existing table is not altered. By default, the text type of the current SQL dialect is used.
     */
    private String sqlSnapshotStateColumnType;


    public boolean isSqlSchemaManagementEnabled() {
        return sqlSchemaManagementEnabled;
    }

    public void setSqlSchemaManagementEnabled(boolean sqlSchemaManagementEnabled) {
        this.sqlSchemaManagementEnabled = sqlSchemaManagementEnabled;
    }

    public String getSqlSchema() {
        return sqlSchema;
    }

    public void setSqlSchema(String sqlSchema) {
        this.sqlSchema = sqlSchema;
    }

    public boolean isSqlGlobalIdCacheDisabled() {
        return sqlGlobalIdCacheDisabled;
    }

    public void setSqlGlobalIdCacheDisabled(boolean sqlGlobalIdCacheDisabled) {
        this.sqlGlobalIdCacheDisabled = sqlGlobalIdCacheDisabled;
    }

    public boolean isSqlSequenceAllocationEnabled() {
        return sqlSequenceAllocationEnabled;
    }

    public void setSqlSequenceAllocationEnabled(boolean sqlSequenceAllocationEnabled) {
        this.sqlSequenceAllocationEnabled = sqlSequenceAllocationEnabled;
    }

    protected String defaultObjectAccessHook(){
        return DEFAULT_OBJECT_ACCESS_HOOK;
    }

    public String getSqlGlobalIdTableName() {
        return sqlGlobalIdTableName;
    }

    public void setSqlGlobalIdTableName(String sqlGlobalIdTableName) {
        this.sqlGlobalIdTableName = sqlGlobalIdTableName;
    }

    public String getSqlCommitTableName() {
        return sqlCommitTableName;
    }

    public void setSqlCommitTableName(String sqlCommitTableName) {
        this.sqlCommitTableName = sqlCommitTableName;
    }

    public String getSqlSnapshotTableName() {
        return sqlSnapshotTableName;
    }

    public void setSqlSnapshotTableName(String sqlSnapshotTableName) {
        this.sqlSnapshotTableName = sqlSnapshotTableName;
    }

    public String getSqlCommitPropertyTableName() {
        return sqlCommitPropertyTableName;
    }

    public void setSqlCommitPropertyTableName(String sqlCommitPropertyTableName) {
        this.sqlCommitPropertyTableName = sqlCommitPropertyTableName;
    }

    public String getSqlGlobalIdSequenceName() {
        return sqlGlobalIdSequenceName;
    }

    public void setSqlGlobalIdSequenceName(String sqlGlobalIdSequenceName) {
        this.sqlGlobalIdSequenceName = sqlGlobalIdSequenceName;
    }

    public String getSqlCommitSequenceName() {
        return sqlCommitSequenceName;
    }

    public void setSqlCommitSequenceName(String sqlCommitSequenceName) {
        this.sqlCommitSequenceName = sqlCommitSequenceName;
    }

    public String getSqlSnapshotSequenceName() {
        return sqlSnapshotSequenceName;
    }

    public void setSqlSnapshotSequenceName(String sqlSnapshotSequenceName) {
        this.sqlSnapshotSequenceName = sqlSnapshotSequenceName;
    }

    public String getSqlSnapshotStateColumnType() {
        return sqlSnapshotStateColumnType;
    }

    public void setSqlSnapshotStateColumnType(String sqlSnapshotStateColumnType) {
        this.sqlSnapshotStateColumnType = sqlSnapshotStateColumnType;
    }
}
