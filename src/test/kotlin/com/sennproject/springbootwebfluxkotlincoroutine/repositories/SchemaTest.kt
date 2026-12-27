package com.sennproject.springbootwebfluxkotlincoroutine.repositories

import com.sennproject.springbootwebfluxkotlincoroutine.AbstractContainerBaseTest
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.annotation.Isolate
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import kotlinx.coroutines.reactor.awaitSingleOrNull
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.io.ClassPathResource
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.r2dbc.connection.init.ResourceDatabasePopulator
import org.springframework.r2dbc.core.DatabaseClient
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.ContextConfiguration
import org.testcontainers.junit.jupiter.Testcontainers

@ApplyExtension(SpringExtension::class)
@Testcontainers
@SpringBootTest(
    properties = ["spring.main.web-application-type=reactive"],
    args = ["-opt-in=kotlin.RequiresOptIn"])
@Isolate
@ActiveProfiles("test")
@ContextConfiguration(initializers = [AbstractContainerBaseTest.Initializer::class])
class SchemaTest : FunSpec() {

    @Autowired
    private lateinit var client: DatabaseClient

    init {
        for (column in listOf("status", "created_at", "updated_at")) {
            test("Rejects NULL in todos.$column") {
                shouldThrow<DataIntegrityViolationException> {
                    client.sql("INSERT INTO todos (task, $column) VALUES ('test', NULL)")
                        .then().awaitSingleOrNull()
                }
            }
        }

        test("Running db/tables.sql again succeeds") {
            ResourceDatabasePopulator(ClassPathResource("db/tables.sql"))
                .populate(client.connectionFactory).awaitSingleOrNull()
        }
    }
}
