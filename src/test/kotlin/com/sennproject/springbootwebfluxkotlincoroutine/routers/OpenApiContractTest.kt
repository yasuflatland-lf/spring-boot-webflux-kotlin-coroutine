package com.sennproject.springbootwebfluxkotlincoroutine.routers

import com.sennproject.springbootwebfluxkotlincoroutine.AbstractContainerBaseTest
import io.kotest.core.annotation.Isolate
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.shouldBe
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.web.reactive.server.WebTestClient
import org.testcontainers.junit.jupiter.Testcontainers
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

@ApplyExtension(SpringExtension::class)
@Testcontainers
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = ["spring.main.web-application-type=reactive"],
    args = ["-opt-in=kotlin.RequiresOptIn"]
)
@Isolate
@ActiveProfiles("test")
@ContextConfiguration(initializers = [AbstractContainerBaseTest.Initializer::class])
class OpenApiContractTest : FunSpec() {

    @LocalServerPort
    private var port: Int = 0

    private fun client() = WebTestClient.bindToServer().baseUrl("http://localhost:$port").build()

    init {
        test("OpenAPI describes the five Todo operations") {
            val body = client().get().uri("/v3/api-docs").exchange()
                .expectStatus().isOk
                .expectBody().returnResult().responseBody
            val docs = JsonMapper.builder().build().readTree(requireNotNull(body))
            val todos = docs.at("/paths/~1todos")
            val byId = docs.at("/paths/~1todos~1{id}")

            val list = todos.required("get")
            val find = byId.required("get")
            val create = todos.required("post")
            val update = todos.required("patch")
            val delete = byId.required("delete")

            val operationIds = listOf(list, find, create, update, delete).map { it.path("operationId").asString() }
            operationIds shouldBe listOf("findAllByStatus", "findById", "create", "update", "delete")

            list.checkResponses("200", "400")
            find.checkResponses("200", "400", "404")
            create.checkResponses("201", "400")
            update.checkResponses("200", "400", "404")
            delete.checkResponses("204", "400", "404")

            val array = list.at("/responses/200").jsonSchema()
            array.path("type").asString() shouldBe "array"
            array.required("items").checkReference("Todo")
            find.at("/responses/200").jsonSchema().checkReference("Todo")
            create.at("/responses/201").jsonSchema().checkReference("Todo")
            update.at("/responses/200").jsonSchema().checkReference("Todo")
            delete.at("/responses/204").has("content") shouldBe false

            create.checkRequest("CreateTodoRequest")
            update.checkRequest("EditTodoRequest")
            val properties = docs.requiredAt("/components/schemas/CreateTodoRequest/properties")
            for (name in listOf("id", "created_at", "updated_at")) {
                properties.has(name) shouldBe false
            }

            val query = list.required("parameters").associateBy { it.path("name").asString() }
            query.keys shouldBe setOf("status", "page", "size")
            query.values.forEach {
                it.path("in").asString() shouldBe "query"
                it.path("required").asBoolean(false) shouldBe false
            }
            val status = query.getValue("status").required("schema")
            status.path("type").asString() shouldBe "boolean"
            status.path("default").isBoolean shouldBe true
            status.path("default").booleanValue() shouldBe false
            query.getValue("page").required("schema").checkInteger(default = 0, minimum = 0)
            query.getValue("size").required("schema").checkInteger(default = 10, minimum = 1, maximum = 100)

            for (operation in listOf(find, delete)) {
                val id = operation.required("parameters").single()
                id.path("name").asString() shouldBe "id"
                id.path("in").asString() shouldBe "path"
                id.path("required").asBoolean() shouldBe true
                id.at("/schema/type").asString() shouldBe "integer"
                id.at("/schema/format").asString() shouldBe "int64"
            }
        }

        test("GET /todos returns JSON for Accept text/plain") {
            client().get().uri("/todos").accept(MediaType.TEXT_PLAIN).exchange()
                .expectStatus().isOk
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody().jsonPath("$").isArray
        }
    }

    private fun JsonNode.jsonSchema() = requiredAt("/content/application~1json/schema")

    private fun JsonNode.checkReference(name: String) {
        path("\$ref").asString() shouldBe "#/components/schemas/$name"
    }

    private fun JsonNode.checkRequest(name: String) {
        val request = required("requestBody")
        request.path("required").asBoolean() shouldBe true
        request.jsonSchema().checkReference(name)
    }

    private fun JsonNode.checkResponses(vararg codes: String) {
        val responses = required("responses")
        responses.propertyNames().toSet() shouldBe codes.toSet()
        for (code in codes.filter { it.startsWith("4") }) {
            responses.required(code).jsonSchema().checkReference("ErrorResponse")
        }
    }

    private fun JsonNode.checkInteger(default: Int, minimum: Int, maximum: Int? = null) {
        path("type").asString() shouldBe "integer"
        required("default").intValue() shouldBe default
        required("minimum").intValue() shouldBe minimum
        get("maximum")?.intValue() shouldBe maximum
    }
}
