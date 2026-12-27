package com.sennproject.springbootwebfluxkotlincoroutine.routers

import com.sennproject.springbootwebfluxkotlincoroutine.AbstractContainerBaseTest
import com.sennproject.springbootwebfluxkotlincoroutine.handlers.CreateTodoRequest
import com.sennproject.springbootwebfluxkotlincoroutine.handlers.EditTodoRequest
import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import com.sennproject.springbootwebfluxkotlincoroutine.repositories.TodoRepository
import com.sennproject.springbootwebfluxkotlincoroutine.utils.TodoTestUtils
import io.kotest.core.annotation.Isolate
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.count
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import org.testcontainers.junit.jupiter.Testcontainers
import java.time.LocalDateTime


@ApplyExtension(SpringExtension::class)
@Testcontainers
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = ["spring.main.web-application-type=reactive"]
)
@Isolate
@ActiveProfiles("test")
@ContextConfiguration(initializers = [AbstractContainerBaseTest.Initializer::class])
class TodoRoutesTest : FunSpec() {

    @Autowired
    private lateinit var todoRepository: TodoRepository

    @LocalServerPort
    private var port: Int = 0

    init {

        beforeEach {
            todoRepository.deleteAll()
        }

        test("Get all todos Smoke Test") {
            val todos = TodoTestUtils.createRandomList(7, 7)
            todoRepository.saveAll(todos).count() shouldBe 7

            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:$port")
                .build()
                .get()
                .uri { uriBuilder ->
                    uriBuilder
                        .path("/todos")
                        .queryParam("status", true)
                        .queryParam("page", 2)
                        .queryParam("size", 3)
                        .build()
                }
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .is2xxSuccessful
                .expectBodyList(Todo::class.java)
                .hasSize(1)
        }

        test("Get all todos no params Test") {
            val todo = arrayListOf<Todo>()

            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:$port")
                .build()
                .get()
                .uri("/todos")
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .is2xxSuccessful
                .expectBody<List<Todo>>()
                .isEqualTo(todo)
        }

        test("Add Smoke test") {
            val todo = CreateTodoRequest(task = "test")

            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:$port")
                .build()
                .post()
                .uri("/todos")
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(todo)
                .exchange()
                .expectStatus()
                .isCreated
        }

        test("Edit Smoke test") {
            // Create a todo
            val todo = Todo.create("test", false, LocalDateTime.now())
            val result = todoRepository.save(todo)
            val beforeAmount = todoRepository.count()
            beforeAmount shouldBe 1

            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:$port")
                .build()
                .patch()
                .uri("/todos")
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(EditTodoRequest(id = result.id, task = "changed"))
                .exchange()
                .expectStatus()
                .isOk

            val changedResult = result.id?.let { todoRepository.findById(it) }

            // Must be properly edited.
            changedResult.shouldNotBeNull()
            changedResult.task shouldBe "changed"
        }

        test("Delete Smoke test") {
            // Create a todo
            val todo = Todo.create("test", false, LocalDateTime.now())
            val result = todoRepository.save(todo)
            val beforeAmount = todoRepository.count()
            beforeAmount shouldBe 1

            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:$port")
                .build()
                .delete()
                .uri { uriBuilder ->
                    uriBuilder
                        .pathSegment("todos", result.id.toString())
                        .build()
                }
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isNoContent

            val afterAmount = todoRepository.count()
            afterAmount shouldBe 0
        }

        test("Edit Error test") {
            // Create a todo
            val result = todoRepository.save(Todo.create("test", false, LocalDateTime.now()))
            val beforeAmount = todoRepository.count()
            beforeAmount shouldBe 1

            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:$port")
                .build()
                .patch()
                .uri("/todos")
                .accept(MediaType.APPLICATION_JSON)
                .bodyValue(EditTodoRequest(id = result.id!! + 1, task = "changed"))
                .exchange()
                .expectStatus()
                .isNotFound

        }

        test("Get all todos data Test") {
            val todoAmount: Long = 10
            val trueAmount = 3
            var todos = TodoTestUtils.createRandomList(todoAmount, trueAmount)

            val check = todoRepository.saveAll(todos)
            check.count() shouldBe todoAmount

            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:$port")
                .build()
                .get()
                .uri { uriBuilder ->
                    uriBuilder
                        .path("/todos")
                        .queryParam("status", true)
                        .queryParam("page", 0)
                        .queryParam("size", 5)
                        .build()
                }
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .is2xxSuccessful
                .expectBodyList(Todo::class.java)
                .hasSize(trueAmount)
                .returnResult()

        }

        test("Get a todo by id Smoke test") {
            val todo = Todo.create("find me", true, LocalDateTime.now())
            val result = todoRepository.save(todo)

            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:$port")
                .build()
                .get()
                .uri { uriBuilder ->
                    uriBuilder
                        .pathSegment("todos", result.id.toString())
                        .build()
                }
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isOk
                .expectBody<Todo>()
                .consumeWith { response ->
                    response.responseBody?.id shouldBe result.id
                    response.responseBody?.task shouldBe "find me"
                    response.responseBody?.status shouldBe true
                }
        }

        test("Get a todo by unknown id Error test") {
            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:$port")
                .build()
                .get()
                .uri { uriBuilder ->
                    uriBuilder
                        .pathSegment("todos", "999999")
                        .build()
                }
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus()
                .isNotFound
        }

        test("Access OpenAPI UI") {
            WebTestClient
                .bindToServer()
                .baseUrl("http://localhost:$port")
                .build()
                .get()
                .uri("/swagger-ui/index.html")
                .accept(MediaType.TEXT_HTML)
                .exchange()
                .expectStatus()
                .isOk
        }
    }

}