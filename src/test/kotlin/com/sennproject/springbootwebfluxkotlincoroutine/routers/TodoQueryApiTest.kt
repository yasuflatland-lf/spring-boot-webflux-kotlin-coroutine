package com.sennproject.springbootwebfluxkotlincoroutine.routers

import com.sennproject.springbootwebfluxkotlincoroutine.AbstractContainerBaseTest
import com.sennproject.springbootwebfluxkotlincoroutine.handlers.ErrorResponse
import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import com.sennproject.springbootwebfluxkotlincoroutine.models.nowMicros
import com.sennproject.springbootwebfluxkotlincoroutine.repositories.TodoRepository
import io.kotest.core.annotation.Isolate
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.Clock

@ApplyExtension(SpringExtension::class)
@Testcontainers
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = ["spring.main.web-application-type=reactive"]
)
@Isolate
@ActiveProfiles("test")
@ContextConfiguration(initializers = [AbstractContainerBaseTest.Initializer::class])
class TodoQueryApiTest : FunSpec() {

    @Autowired
    private lateinit var repository: TodoRepository

    @Autowired
    private lateinit var clock: Clock

    @LocalServerPort
    private var port: Int = 0

    private lateinit var client: WebTestClient

    init {
        beforeEach {
            repository.deleteAll()
            client = WebTestClient.bindToServer().baseUrl("http://localhost:$port").build()
        }

        test("GET by id returns the saved todo") {
            val saved = saveTodos(1, status = true).single()

            get("/todos/${saved.id}")
                .expectStatus().isOk
                .expectBody<Todo>().isEqualTo(saved)
        }

        test("GET by unknown id returns 404 with a message") {
            get("/todos/999999")
                .expectStatus().isNotFound
                .expectBody<ErrorResponse>().isEqualTo(ErrorResponse("Todo 999999 does not exist"))
        }

        test("GET without parameters returns the ten newest open todos in descending id order") {
            val open = saveTodos(12, status = false)
            saveTodos(2, status = true)

            expectTodos("/todos", open.sortedByDescending { it.id }.take(10))
        }

        test("GET with status=TRUE returns only completed todos in descending id order") {
            val completed = saveTodos(3, status = true)
            saveTodos(2, status = false)

            expectTodos("/todos?status=TRUE", completed.sortedByDescending { it.id })
        }

        test("GET with no matching todos returns an empty array") {
            saveTodos(1, status = true)

            expectTodos("/todos?status=FaLsE", emptyList())
        }

        test("GET accepts a page size of 100") {
            val open = saveTodos(12, status = false)

            expectTodos("/todos?size=100", open.sortedByDescending { it.id })
        }

        test("GET returns the oldest of seven completed todos on page two with size three") {
            val completed = saveTodos(7, status = true)

            expectTodos("/todos?status=true&page=2&size=3", listOf(completed.minBy { it.id!! }))
        }

        val invalidRequests = mapOf(
            "/todos/abc" to "id must be an integer",
            "/todos/1.5" to "id must be an integer",
            "/todos?status=yes" to "status must be true or false",
            "/todos?status=1" to "status must be true or false",
            "/todos?page=-1" to "page must be an integer of 0 or more",
            "/todos?page=abc" to "page must be an integer of 0 or more",
            "/todos?size=0" to "size must be an integer from 1 to 100",
            "/todos?size=101" to "size must be an integer from 1 to 100",
            "/todos?size=abc" to "size must be an integer from 1 to 100",
            "/todos?size=2147483647" to "size must be an integer from 1 to 100"
        )
        for ((uri, message) in invalidRequests) {
            test("GET $uri returns 400 with the validation message") {
                get(uri)
                    .expectStatus().isBadRequest
                    .expectBody<ErrorResponse>().isEqualTo(ErrorResponse(message))
            }
        }
    }

    private suspend fun saveTodos(count: Int, status: Boolean): List<Todo> =
        List(count) { index ->
            repository.save(Todo.create("Task $index", status, clock.nowMicros()))
        }

    private fun get(uri: String): WebTestClient.ResponseSpec =
        client.get().uri(uri).accept(APPLICATION_JSON).exchange()
            .expectHeader().contentTypeCompatibleWith(APPLICATION_JSON)

    private fun expectTodos(uri: String, expected: List<Todo>) {
        get(uri)
            .expectStatus().isOk
            .expectBody<List<Todo>>().isEqualTo(expected)
    }
}
