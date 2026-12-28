package com.sennproject.springbootwebfluxkotlincoroutine.handlers

import com.sennproject.springbootwebfluxkotlincoroutine.models.InvalidTodoException
import com.sennproject.springbootwebfluxkotlincoroutine.models.TodoNotFoundException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CancellationException
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import org.springframework.web.reactive.function.server.*
import org.springframework.web.server.ServerWebInputException

/**
 * @author Yasuyuki Takeo
 */
class ErrorResponsesTest : FunSpec({
    val client = WebTestClient.bindToRouterFunction(coRouter {
        GET("/invalid") {
            respondingErrors { throw InvalidTodoException("task is required") }
        }
        GET("/malformed") {
            respondingErrors { throw ServerWebInputException("internal detail") }
        }
        GET("/missing") {
            respondingErrors { throw TodoNotFoundException(42L) }
        }
        POST("/todos") { request ->
            respondingErrors {
                request.awaitBody<CreateTodoRequest>()
                ServerResponse.ok().buildAndAwait()
            }
        }
        GET("/todos/{id}") { request ->
            respondingErrors { ServerResponse.ok().bodyValueAndAwait(request.todoId()) }
        }
    }).build()

    fun WebTestClient.ResponseSpec.expectError(status: Int, message: String) {
        expectStatus().isEqualTo(status)
            .expectHeader().contentType(APPLICATION_JSON)
            .expectBody().json("""{"message":"$message"}""", JsonCompareMode.STRICT)
    }

    test("invalid input returns 400 with the validation message") {
        client.get().uri("/invalid").exchange().expectError(400, "task is required")
    }

    test("a web input exception returns 400 without exposing its details") {
        client.get().uri("/malformed").exchange().expectError(400, "request is malformed")
    }

    test("broken JSON read by awaitBody returns 400") {
        client.post().uri("/todos").contentType(APPLICATION_JSON)
            .bodyValue("{").exchange().expectError(400, "request is malformed")
    }

    test("a missing todo returns 404 with its id") {
        client.get().uri("/missing").exchange().expectError(404, "Todo 42 does not exist")
    }

    test("cancellation propagates") {
        shouldThrow<CancellationException> {
            respondingErrors { throw CancellationException("cancelled") }
        }.message shouldBe "cancelled"
    }

    test("unexpected failures propagate") {
        shouldThrow<IllegalStateException> {
            respondingErrors { throw IllegalStateException("unexpected") }
        }.message shouldBe "unexpected"
    }

    test("a successful response passes through unchanged") {
        val response = ServerResponse.noContent().buildAndAwait()
        (respondingErrors { response } === response) shouldBe true
    }

    test("todoId reads a Long path variable") {
        client.get().uri("/todos/3000000000").exchange()
            .expectStatus().isOk
            .expectBody<Long>().isEqualTo(3000000000L)
    }

    test("todoId rejects a non-numeric path variable") {
        client.get().uri("/todos/abc").exchange().expectError(400, "id must be an integer")
    }
})
