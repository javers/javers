package org.javers.repository.sql;

import org.javers.core.AbstractContainerBuilder;
import org.javers.repository.sql.codecs.CdoSnapshotStateCodec;
import org.javers.repository.sql.pico.JaversSqlModule;
import org.javers.repository.sql.session.SessionFactory;
import org.polyjdbc.core.PolyJDBC;
import org.polyjdbc.core.PolyJDBCBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.SQLException;

import static org.javers.common.string.Strings.isNonEmpty;

/**
 * @author bartosz walacik
 */
public class SqlRepositoryBuilder extends AbstractContainerBuilder {
    private static final Logger logger = LoggerFactory.getLogger(SqlRepositoryBuilder.class);

    private DialectName dialectName;
    private ConnectionProvider connectionProvider;
    private CdoSnapshotStateCodec cdoSnapshotStateCodec = CdoSnapshotStateCodec.noop();

    private String schemaName;
    private boolean globalIdCacheDisabled;
    private boolean sequenceAllocationEnabled = true;
    private boolean schemaManagementEnabled = true;

    private String globalIdTableName;
    private String commitTableName;
    private String snapshotTableName;
    private String commitPropertyTableName;

    private String globalIdSequenceName;
    private String commitSequenceName;
    private String snapshotSequenceName;

    private String snapshotStateColumnType;

    public SqlRepositoryBuilder() {
    }

    public static SqlRepositoryBuilder sqlRepository() {
        return new SqlRepositoryBuilder();
    }

    public SqlRepositoryBuilder withDialect(DialectName dialect) {
        dialectName = dialect;
        return this;
    }

    public SqlRepositoryBuilder withConnectionProvider(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
        return this;
    }

    public SqlRepositoryBuilder withCdoSnapshotStateCodec(CdoSnapshotStateCodec cdoSnapshotStateCodec) {
        this.cdoSnapshotStateCodec = cdoSnapshotStateCodec;
        return this;
    }

    /**
     * This function sets a schema to be used for creation and updating tables. When passing a schema name make sure
     * that the schema has been created in the database before running JaVers. If schemaName is null or empty, the default
     * schema is used instead.
     *
     * @since 2.4
     */
    public SqlRepositoryBuilder withSchema(String schemaName) {
        if (isNonEmpty(schemaName)) {
            this.schemaName = schemaName;
        }
        return this;
    }

    /**
     * Since 2.7.2, JaversTransactionalDecorator evicts the cache on transaction rollback,
     * so there are no known reasons to disable it.
     */
    public SqlRepositoryBuilder withGlobalIdCacheDisabled(boolean globalIdCacheDisabled) {
        this.globalIdCacheDisabled = globalIdCacheDisabled;
        return this;
    }

    /**
     * Controls whether JaVers uses Sequence Allocation (batched pre-fetching) when generating
     * primary keys for the {@code jv_commit} and {@code jv_global_id} tables.<br/>
     * Enabled by default.
     * <br/><br/>
     *
     * <b>When enabled</b>, JaVers fetches the next DB sequence value once and then hands
     * out a pre-allocated block of {@code 100} consecutive PKs locally, hitting the database
     * only when the block is exhausted. This is efficient for single-database deployments.
     * <br/><br/>
     *
     * <b>When disabled</b>, JaVers calls the DB sequence next value on every insert.
     * This approach is required in:
     * <ul>
     * <li>
     *     multi-tenant setups where a single JaVers instance connects to
     *     different databases at runtime,
     * </li>
     * <li>
     *     or in any situation where the DB sequence might be reset or jump backwards (e.g. after a restore from backup).
     * </li>
     * </ul>
     *
     * See the Javadoc of {@link org.javers.repository.sql.session.Sequence} for known limitations of the Sequence Allocation strategy.
     *
     * @param sequenceAllocationEnabled {@code false} to disable batched pre-fetching and call the
     *                                  DB sequence on every commit
     */
    public SqlRepositoryBuilder withSequenceAllocationEnabled(boolean sequenceAllocationEnabled) {
        this.sequenceAllocationEnabled = sequenceAllocationEnabled;
        return this;
    }

    public SqlRepositoryBuilder withSchemaManagementEnabled(boolean schemaManagementEnabled){
        this.schemaManagementEnabled = schemaManagementEnabled;
        return this;
    }

    public SqlRepositoryBuilder withGlobalIdTableName(String globalIdTableName) {
        if(isNonEmpty(globalIdTableName)) {
            this.globalIdTableName = globalIdTableName;
        }
        return this;
    }

    public SqlRepositoryBuilder withCommitTableName(String commitTableName) {
        if(isNonEmpty(commitTableName)) {
            this.commitTableName = commitTableName;
        }
        return this;
    }

    public SqlRepositoryBuilder withSnapshotTableName(String snapshotTableName) {
        if(isNonEmpty(snapshotTableName)) {
            this.snapshotTableName = snapshotTableName;
        }
        return this;
    }

    public SqlRepositoryBuilder withCommitPropertyTableName(String commitPropertyTableName) {
        if(isNonEmpty(commitPropertyTableName)) {
            this.commitPropertyTableName = commitPropertyTableName;
        }
        return this;
    }

    public SqlRepositoryBuilder withGlobalIdSequenceName(String globalIdSequenceName) {
        if(isNonEmpty(globalIdSequenceName)) {
            this.globalIdSequenceName = globalIdSequenceName;
        }
        return this;
    }

    public SqlRepositoryBuilder withCommitSequenceName(String commitSequenceName) {
        if(isNonEmpty(commitSequenceName)) {
            this.commitSequenceName = commitSequenceName;
        }
        return this;
    }

    public SqlRepositoryBuilder withSnapshotSequenceName(String snapshotSequenceName) {
        if(isNonEmpty(snapshotSequenceName)) {
            this.snapshotSequenceName = snapshotSequenceName;
        }
        return this;
    }

    /**
     * Overrides the SQL type of the {@code state} column in the snapshot table,
     * where JaVers saves the state of domain objects as JSON.
     * <br/><br/>
     *
     * By default, JaVers uses the proper type for your SQL dialect.
     * Override it only if you have a good reason. The typical one is MySQL (and MariaDB),
     * where the default {@code TEXT} is limited to 64 KB
     * and saving a bigger snapshot fails. In this case, use {@code LONGTEXT}.
     * <br/><br/>
     *
     * The type is used only when JaVers creates the table,
     * an existing table has to be altered manually.
     *
     * @param snapshotStateColumnType null or blank means the default type
     * @see <a href="https://javers.org/documentation/repository-configuration/#snapshot-state-column-type">Snapshot state column type</a>
     */
    public SqlRepositoryBuilder withSnapshotStateColumnType(String snapshotStateColumnType) {
        if(snapshotStateColumnType != null && !snapshotStateColumnType.isBlank()) {
            this.snapshotStateColumnType = snapshotStateColumnType;
        }
        return this;
    }

    public JaversSqlRepository build() {
        logger.info("starting SqlRepository...");
        logger.info("  dialect:                  {}", dialectName);
        logger.info("  schemaManagementEnabled:  {}", schemaManagementEnabled);
        logger.info("  schema name:              {}", schemaName);
        logger.info("  globalIdCacheDisabled:    {}", globalIdCacheDisabled);
        logger.info("  sequenceAllocationEnabled: {}", sequenceAllocationEnabled);
        bootContainer();

        SqlRepositoryConfiguration config =
                new SqlRepositoryConfiguration(globalIdCacheDisabled, sequenceAllocationEnabled, schemaName, schemaManagementEnabled,
                        globalIdTableName, commitTableName, snapshotTableName, commitPropertyTableName,
                        globalIdSequenceName, commitSequenceName, snapshotSequenceName,
                        snapshotStateColumnType);
        addComponent(config);

        PolyJDBC polyJDBC = PolyJDBCBuilder.polyJDBC(dialectName.getPolyDialect(), config.getSchemaName())
                .usingManagedConnections(() -> connectionProvider.getConnection()).build();

        SessionFactory sessionFactory = new SessionFactory(dialectName, connectionProvider, config);

        addComponent(polyJDBC);
        addComponent(sessionFactory);
        addComponent(cdoSnapshotStateCodec);

        addModule(new JaversSqlModule());

        addComponent(dialectName.getPolyDialect());
        addComponent(connectionProvider);
        return getContainerComponent(JaversSqlRepository.class);
    }

    /**
     * For testing only
     */
    @Override
    protected <T> T getContainerComponent(Class<T> ofClass) {
        return super.getContainerComponent(ofClass);
    }
}
