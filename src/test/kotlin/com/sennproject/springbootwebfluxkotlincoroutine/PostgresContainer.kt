package com.sennproject.springbootwebfluxkotlincoroutine

import org.springframework.boot.test.util.TestPropertyValues
import org.springframework.context.ApplicationContextInitializer
import org.springframework.context.ConfigurableApplicationContext
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName

/**
 * @author Yasuyuki Takeo
 */
object PostgresContainer {
    val postgres = PostgreSQLContainer(DockerImageName.parse("postgres:19")).apply {
        withUsername("test")
        withPassword("password")
        withDatabaseName("test")
        start()
    }
}

/**
 * @author Yasuyuki Takeo
 */
class PostgresInitializer : ApplicationContextInitializer<ConfigurableApplicationContext> {
    override fun initialize(applicationContext: ConfigurableApplicationContext) {
        val postgres = PostgresContainer.postgres
        TestPropertyValues.of(
            "spring.r2dbc.url=${postgres.jdbcUrl.replace("jdbc", "r2dbc")}",
            "spring.r2dbc.username=${postgres.username}",
            "spring.r2dbc.password=${postgres.password}"
        ).applyTo(applicationContext.environment)
    }
}
