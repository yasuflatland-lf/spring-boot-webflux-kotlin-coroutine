package com.sennproject.springbootwebfluxkotlincoroutine.routers

import com.sennproject.springbootwebfluxkotlincoroutine.AbstractContainerBaseTest
import com.sennproject.springbootwebfluxkotlincoroutine.handlers.TodoCommandHandler
import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import com.sennproject.springbootwebfluxkotlincoroutine.repositories.TodoRepository
import io.kotest.core.annotation.Isolate
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.date.shouldBeAfter
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import org.springframework.web.reactive.function.server.coRouter
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.Clock
import java.time.LocalDateTime

/**
 * @author Yasuyuki Takeo
 */
@ApplyExtension(SpringExtension::class)
@Testcontainers
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = ["spring.main.web-application-type=reactive"]
)
@Isolate
@ActiveProfiles("test")
@ContextConfiguration(initializers = [AbstractContainerBaseTest.Initializer::class])
class TodoCommandApiTest : FunSpec() {
    @Autowired
    private lateinit var todoRepository: TodoRepository

    @LocalServerPort
    private var port: Int = 0

    private lateinit var client: WebTestClient
    private val old = LocalDateTime.of(2020, 1, 2, 3, 4, 5)
    private val timestamps = """"created_at":"2000-01-01T00:00:00","updated_at":"2001-01-01T00:00:00""""

    private suspend fun seed(status: Boolean = false): Todo =
        todoRepository.save(Todo.create("a", status, old))

    private fun WebTestClient.RequestBodyUriSpec.sendJson(body: String?): WebTestClient.ResponseSpec {
        val request = uri("/todos").contentType(APPLICATION_JSON)
        return if (body == null) request.exchange() else request.bodyValue(body).exchange()
    }

    private suspend fun WebTestClient.ResponseSpec.expectError(status: Int, message: String, remaining: Todo?) {
        expectStatus().isEqualTo(status)
            .expectHeader().contentType(APPLICATION_JSON)
            .expectBody().json("""{"message":"$message"}""", JsonCompareMode.STRICT)
        todoRepository.count() shouldBe if (remaining == null) 0L else 1L
        if (remaining != null) todoRepository.findById(remaining.id!!) shouldBe remaining
    }

    private suspend fun post(body: String): Todo {
        val result = client.post().sendJson(body).expectStatus().isCreated
            .expectBody<Todo>().returnResult()
        val todo = result.responseBody.shouldNotBeNull()
        val id = todo.id.shouldNotBeNull()
        result.responseHeaders.location.toString() shouldBe "/todos/$id"
        todoRepository.findById(id) shouldBe todo
        return todo
    }

    private suspend fun patch(body: String, expected: Todo) {
        val todo = client.patch().sendJson(body).expectStatus().isOk
            .expectBody<Todo>().returnResult().responseBody.shouldNotBeNull()
        todo shouldBe expected.copy(updated_at = todo.updated_at)
        todo.updated_at shouldBeAfter expected.updated_at
        todoRepository.count() shouldBe 1L
        todoRepository.findById(expected.id!!) shouldBe todo
    }

    init {
        beforeEach {
            todoRepository.deleteAll()
            client = WebTestClient.bindToServer().baseUrl("http://localhost:$port").build()
        }

        test("POST creates a pending Todo with matching timestamps") {
            val todo = post("""{"task":"a"}""")
            todoRepository.count() shouldBe 1L
            todo.task shouldBe "a"
            todo.status shouldBe false
            todo.created_at shouldBe todo.updated_at
        }

        test("POST ignores an existing id and client timestamps") {
            val original = seed().copy()
            val todo = post("""{"id":${original.id},"task":"b","status":true,$timestamps}""")
            todoRepository.count() shouldBe 2L
            todoRepository.findById(original.id!!) shouldBe original
            todo.id shouldNotBe original.id
            todo.task shouldBe "b"
            todo.status shouldBe true
            todo.created_at shouldBe todo.updated_at
            todo.created_at shouldNotBe LocalDateTime.of(2000, 1, 1, 0, 0)
            todo.created_at shouldNotBe LocalDateTime.of(2001, 1, 1, 0, 0)
        }

        listOf(
            Triple("missing task", "{}", "task is required"),
            Triple("null task", """{"task":null}""", "task is required"),
            Triple("empty task", """{"task":""}""", "task must not be blank"),
            Triple("blank task", """{"task":"  "}""", "task must not be blank"),
            Triple("long task", """{"task":"${"a".repeat(1001)}"}""", "task must be at most 1000 characters"),
            Triple("NUL", """{"task":"a\u0000b"}""", "task must not contain NUL"),
            Triple("empty body", null, "task is required"),
            Triple("null body", "null", "task is required"),
            Triple("broken JSON", "{", "request is malformed")
        ).forEach { (name, body, message) ->
            test("POST rejects $name") {
                val original = seed()
                client.post().sendJson(body).expectError(400, message, original)
            }
        }

        test("PATCH changes only status") {
            val todo = seed()
            patch("""{"id":${todo.id},"status":true}""", todo.copy(status = true))
        }

        test("PATCH changes only task on a completed Todo") {
            val todo = seed(status = true)
            patch("""{"id":${todo.id},"task":"b"}""", todo.copy(task = "b"))
        }

        test("PATCH ignores client timestamps") {
            val todo = seed()
            patch("""{"id":${todo.id},"task":"b",$timestamps}""", todo.copy(task = "b"))
        }

        listOf(
            Triple("missing id", """{"task":"b"}""", "id is required"),
            Triple("empty body", null, "id is required"),
            Triple("null body", "null", "id is required"),
            Triple("broken JSON", "{", "request is malformed")
        ).forEach { (name, body, message) ->
            test("PATCH rejects $name") {
                val original = seed()
                client.patch().sendJson(body).expectError(400, message, original)
            }
        }

        test("PATCH requires a task or status") {
            val todo = seed()
            client.patch().sendJson("""{"id":${todo.id}}""")
                .expectError(400, "task or status is required", todo)
        }

        test("PATCH rejects a blank task") {
            val todo = seed()
            client.patch().sendJson("""{"id":${todo.id},"task":" "}""")
                .expectError(400, "task must not be blank", todo)
        }

        test("PATCH rejects an unknown id") {
            val todo = seed()
            val id = todo.id!! + 1
            client.patch().sendJson("""{"id":$id,"task":"b"}""")
                .expectError(404, "Todo $id does not exist", todo)
        }

        test("PATCH returns 404 when deleted between the lookup and the update") {
            val id = seed().id!!
            val repository = object : TodoRepository by todoRepository {
                override suspend fun findById(id: Long) =
                    todoRepository.findById(id).also { todoRepository.removeById(id) }
            }
            val commands = TodoCommandHandler(repository, Clock.systemDefaultZone())
            val router = coRouter { PATCH("/todos", commands::update) }
            WebTestClient.bindToRouterFunction(router).build().patch()
                .sendJson("""{"id":$id,"task":"b"}""")
                .expectError(404, "Todo $id does not exist", null)
        }

        test("DELETE removes the Todo once") {
            val id = seed().id!!
            client.delete().uri("/todos/$id").exchange().expectStatus().isNoContent.expectBody().isEmpty()
            todoRepository.count() shouldBe 0L
            client.delete().uri("/todos/$id").exchange().expectError(404, "Todo $id does not exist", null)
        }

        test("DELETE rejects a non-numeric id") {
            val todo = seed()
            client.delete().uri("/todos/abc").exchange().expectError(400, "id must be an integer", todo)
        }
    }
}
