package com.sennproject.springbootwebfluxkotlincoroutine.repositories

import com.sennproject.springbootwebfluxkotlincoroutine.IntegrationSpec
import io.kotest.assertions.throwables.shouldThrow
import kotlinx.coroutines.reactor.awaitSingleOrNull
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.io.ClassPathResource
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.r2dbc.connection.init.ResourceDatabasePopulator
import org.springframework.r2dbc.core.DatabaseClient

class SchemaTest : IntegrationSpec() {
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
