package org.javers.repository.sql.integration.opendatabases

import org.javers.repository.sql.MySqlRepositoryE2ETest

import java.sql.Connection
import java.sql.DriverManager

class MySqlIntegrationTest extends MySqlRepositoryE2ETest {

    @Override
    Connection createConnection() {
        DriverManager.getConnection("jdbc:mysql://localhost/travis_ci_test", "javers", "javers");
    }
}
