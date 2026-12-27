package com.sennproject.springbootwebfluxkotlincoroutine.repositories

import com.sennproject.springbootwebfluxkotlincoroutine.AbstractContainerBaseTest
import io.kotest.core.annotation.Isolate
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import kotlinx.coroutines.reactor.awaitSingle
import kotlinx.coroutines.reactor.awaitSingleOrNull
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.core.io.ClassPathResource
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
class SchemaMigrationTest : FunSpec() {

    @Autowired
    private lateinit var client: DatabaseClient

    private val populator = ResourceDatabasePopulator(ClassPathResource("db/tables.sql"))

    init {
        beforeEach {
            dropTodos()
        }

        afterEach {
            // Other tests share the container and may reuse the initialized Spring context.
            dropTodos()
            migrate()
        }

        test("Creates the todos schema in an empty database") {
            migrate()
            assertSchema()
        }

        test("Backfills legacy todos and can run again on the next startup") {
            client.sql(
                """
                CREATE TABLE IF NOT EXISTS todos (
                    id SERIAL PRIMARY KEY,
                    task TEXT NOT NULL,
                    status BOOLEAN DEFAULT FALSE,
                    created_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMPTZ DEFAULT CURRENT_TIMESTAMP
                )
                """.trimIndent()
            ).then().awaitSingleOrNull()
            client.sql(
                "INSERT INTO todos (task, status, created_at, updated_at) VALUES ('legacy', NULL, NULL, NULL)"
            ).then().awaitSingleOrNull()

            migrate()
            val todo = client.sql("SELECT * FROM todos WHERE task = 'legacy'").fetch().one().awaitSingle()
            todo["status"] shouldBe false
            todo["created_at"] shouldNotBe null
            todo["updated_at"] shouldNotBe null
            assertSchema()

            migrate()
            assertSchema()
        }
    }

    private suspend fun dropTodos() {
        client.sql("DROP TABLE IF EXISTS todos").then().awaitSingleOrNull()
    }

    private suspend fun migrate() {
        populator.populate(client.connectionFactory).awaitSingleOrNull()
    }

    private suspend fun assertSchema() {
        val schema = client.sql(
            """
            SELECT count(*) FILTER (WHERE column_name IN ('status', 'created_at', 'updated_at')
                                    AND is_nullable = 'NO') AS required_columns,
                   max(data_type) FILTER (WHERE column_name = 'id') AS id_type,
                   (SELECT data_type FROM information_schema.sequences
                    WHERE sequence_schema = current_schema() AND sequence_name = 'todos_id_seq') AS sequence_type,
                   EXISTS (SELECT FROM pg_indexes WHERE schemaname = current_schema()
                           AND tablename = 'todos' AND indexname = 'todos_status_id_idx') AS has_index
            FROM information_schema.columns
            WHERE table_schema = current_schema() AND table_name = 'todos'
            """.trimIndent()
        ).fetch().one().awaitSingle()
        schema["required_columns"] shouldBe 3L
        schema["id_type"] shouldBe "bigint"
        schema["sequence_type"] shouldBe "bigint"
        schema["has_index"] shouldBe true
    }
}
