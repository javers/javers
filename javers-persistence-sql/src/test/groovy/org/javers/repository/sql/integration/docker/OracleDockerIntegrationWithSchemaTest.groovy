package org.javers.repository.sql.integration.docker

import org.javers.repository.sql.DialectName
import org.javers.repository.sql.JaversSqlRepositoryE2ETest
import org.testcontainers.oracle.OracleContainer
import org.testcontainers.spock.Testcontainers
import org.testcontainers.utility.MountableFile
import spock.lang.Shared

import java.sql.Connection
import java.sql.DriverManager

@Testcontainers
class OracleDockerIntegrationWithSchemaTest extends JaversSqlRepositoryE2ETest {

    @Shared
    public OracleContainer oracle = new OracleContainer("gvenzl/oracle-free:23-slim-faststart")
            .withCopyFileToContainer(
                    MountableFile.forClasspathResource("init_oracle_with_schema.sql"),
                    "/container-entrypoint-initdb.d/init.sql")

    Connection createConnection() {
       String url = oracle.getJdbcUrl()
       String user = oracle.getUsername()
       String pass = oracle.getPassword()

       DriverManager.getConnection(url, user, pass)
    }

    DialectName getDialect() {
        DialectName.ORACLE
    }

    String getSchema() {
        return "javers"
    }
}
