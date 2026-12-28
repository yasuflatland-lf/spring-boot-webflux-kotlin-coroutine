package com.sennproject.springbootwebfluxkotlincoroutine.routers

import com.sennproject.springbootwebfluxkotlincoroutine.IntegrationSpec
import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.web.reactive.server.expectBody
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

/**
 * @author Yasuyuki Takeo
 */
class TodoApiExampleTest : IntegrationSpec() {
    init {
        test("Swagger UI returns 200") {
            client().get().uri("/webjars/swagger-ui/index.html").exchange()
                .expectStatus().isOk.expectBody().returnResult()
        }

        test("POST accepts the documented CreateTodoRequest example") {
            val docs = client().get().uri("/v3/api-docs").exchange()
                .expectStatus().isOk.expectBody<JsonNode>().returnResult().responseBody.shouldNotBeNull()
            val schema = docs.requiredAt("/components/schemas/CreateTodoRequest")
            val example = schema.get("example") ?: JsonMapper.builder().build().createObjectNode().apply {
                val properties = schema.required("properties")
                for (name in properties.propertyNames()) {
                    set(name, properties.required(name).required("example"))
                }
            }

            val created = client().post().uri("/todos").contentType(APPLICATION_JSON)
                .bodyValue(example).exchange().expectStatus().isCreated
                .expectBody<Todo>().returnResult().responseBody.shouldNotBeNull()
            created.task shouldBe example.required("task").asString()
            created.status shouldBe example.required("status").asBoolean()
        }
    }
}
