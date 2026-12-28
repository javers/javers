package org.javers.repository.sql.integration.docker

import org.javers.repository.sql.MySqlRepositoryE2ETest
import org.testcontainers.containers.MySQLContainer
import org.testcontainers.spock.Testcontainers
import spock.lang.Shared

import java.sql.Connection
import java.sql.DriverManager

@Testcontainers
class MySqlDockerIntegrationTest extends MySqlRepositoryE2ETest {

    @Shared
    public MySQLContainer mysql = new MySQLContainer("mysql:8.4")

    Connection createConnection() {
       String url = mysql.jdbcUrl
       String user = mysql.username
       String pass = mysql.password

       DriverManager.getConnection(url, user, pass)
    }
}
