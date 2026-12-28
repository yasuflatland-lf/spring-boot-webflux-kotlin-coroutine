package com.sennproject.springbootwebfluxkotlincoroutine.routers

import com.sennproject.springbootwebfluxkotlincoroutine.IntegrationSpec
import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import com.sennproject.springbootwebfluxkotlincoroutine.models.TodoTask.MAX_LENGTH
import com.sennproject.springbootwebfluxkotlincoroutine.utils.TodoTestUtils
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.RandomSource
import io.kotest.property.arbitrary.*
import io.kotest.property.checkAll
import kotlinx.coroutines.flow.toList
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.reactive.server.expectBody
import java.time.Instant
import java.time.temporal.ChronoUnit

private const val ITERATIONS = 50

// Unlike Arb.choice, oneOf keeps the shrinks of the chosen Arb.
private fun <A> oneOf(vararg arbs: Arb<A>): Arb<A> = object : Arb<A>() {
    override fun edgecase(rs: RandomSource) = arbs.toList().edgecase(rs)
    override fun sample(rs: RandomSource) = arbs.random(rs.random).sample(rs)
}

// Valid text must be well-formed UTF-16. POST and PATCH reject unpaired surrogates.
private val bmp = Arb.int(1..0xffff).filter { it !in 0xd800..0xdfff }.map(::Codepoint)
private val mixed = oneOf(
    Arb.int(32..126).map(::Codepoint),
    Arb.int(1..31).map(::Codepoint),
    bmp,
    Arb.int(0x10000..0x10ffff).map(::Codepoint)
)
private val validText = oneOf(
    Arb.string(1..MAX_LENGTH, bmp),
    Arb.string(1..MAX_LENGTH, mixed),
    Arb.string(1..(MAX_LENGTH / 2 - 1), mixed).map { " $it\t" }
).withEdgecases("x", "界".repeat(MAX_LENGTH), " \n😀\t")
    .filter { it.length in 1..MAX_LENGTH && it.isNotBlank() && '\u0000' !in it && it.isWellFormed() }

private fun String.isWellFormed() = codePoints().noneMatch { it in 0xd800..0xdfff }

private val invalidText = oneOf(
    Arb.constant(""),
    Arb.bind(
        validText.filter { it.length < MAX_LENGTH },
        Arb.int(0..MAX_LENGTH),
        Arb.int(0xd800..0xdfff)
    ) { text, position, surrogate ->
        val index = text.offsetByCodePoints(0, position % (text.codePointCount(0, text.length) + 1))
        text.substring(0, index) + surrogate.toChar() + text.substring(index)
    }.withEdgecases("\ud800"),
    Arb.string(1..MAX_LENGTH, " \t\n\r\u000c\u00a0\u2003\u3000").filter { it.isBlank() },
    Arb.string((MAX_LENGTH + 1)..(MAX_LENGTH + 500), bmp).filter { it.length > MAX_LENGTH && it.isNotBlank() },
    Arb.bind(validText, Arb.int(0..MAX_LENGTH)) { text, position ->
        val index = text.offsetByCodePoints(0, position % (text.codePointCount(0, text.length) + 1))
        text.substring(0, index) + '\u0000' + text.substring(index)
    }
)

private val timestamp = oneOf<Any?>(
    Arb.int(1..9999).map { "${it.toString().padStart(4, '0')}-01-01T12:30:45Z" },
    Arb.string(0..40, mixed),
    Arb.long(),
    Arb.constant(null)
)

private val patchFields = oneOf(
    validText.map { mapOf("task" to it) },
    Arb.boolean().map { mapOf("status" to it) },
    Arb.bind(validText, Arb.boolean()) { task, status -> mapOf("task" to task, "status" to status) }
)

private val parameter = oneOf(
    Arb.string(0..100, mixed).filter { it.isWellFormed() },
    Arb.element(
        "-2147483649", "-2147483648", "2147483647", "2147483648",
        "-9223372036854775809", "-9223372036854775808", "9223372036854775807", "9223372036854775808",
        "true", "TRUE", "TrUe", "false", "FALSE", "FaLsE", "", "%", "/", "?", "#", "..", "\u0000", "日本語😀"
    )
)

/**
 * @author Yasuyuki Takeo
 */
class TodoApiPropertyTest : IntegrationSpec() {
    init {
        test("P1 POST creates a Todo with equal timestamps and GET returns it unchanged") {
            checkAll(ITERATIONS, validText, Arb.boolean()) { task, status ->
                val created = client().post().send(mapOf("task" to task, "status" to status))
                    .expectStatus().isCreated.todo()
                val id = created.id.shouldNotBeNull()
                created.task shouldBe task
                created.status shouldBe status
                created.created_at shouldBe created.updated_at

                client().get().uri("/todos/{id}", id).exchange().expectStatus().isOk.todo() shouldBe created
            }
        }

        test("P2 POST and PATCH reject invalid text with 400 and leave all Todos unchanged") {
            seedOthers()
            val id = insert("original", false)
            checkAll(ITERATIONS, invalidText, Arb.boolean()) { task, status ->
                val before = snapshot()
                client().post().send(mapOf("task" to task, "status" to status))
                    .expectStatus().isBadRequest.expectBody().returnResult()
                snapshot() shouldBe before
                client().patch().send(mapOf("id" to id, "task" to task, "status" to status))
                    .expectStatus().isBadRequest.expectBody().returnResult()
                snapshot() shouldBe before
            }
        }

        test("P3 POST ignores supplied identifiers and timestamps and adds exactly one new Todo") {
            seedOthers()
            val suppliedId = oneOf<Any?>(
                Arb.element(snapshot().keys.toList()), Arb.long(), Arb.long(Long.MIN_VALUE..-1L),
                Arb.constant(Long.MAX_VALUE), Arb.constant(null), Arb.string(0..40, mixed)
            )
            checkAll(ITERATIONS, suppliedId, timestamp, timestamp) { id, createdAt, updatedAt ->
                val before = snapshot()
                val start = Instant.now().truncatedTo(ChronoUnit.MICROS)
                val created = client().post().send(
                    mapOf("task" to "new", "id" to id, "created_at" to createdAt, "updated_at" to updatedAt)
                ).expectStatus().isCreated.todo()
                val newId = created.id.shouldNotBeNull()
                before.containsKey(newId) shouldBe false
                (created.created_at in start..Instant.now()) shouldBe true
                created.created_at shouldBe created.updated_at
                snapshot() shouldBe before + (newId to created)
            }
        }

        test("P4 PATCH changes only supplied fields and never moves updated_at backwards") {
            seedOthers()
            checkAll(ITERATIONS, patchFields, Arb.boolean()) { fields, initialStatus ->
                val id = insert("original", initialStatus)
                val before = snapshot()
                val original = before.getValue(id)
                val updated = client().patch().send(fields + ("id" to id)).expectStatus().isOk.todo()
                updated shouldBe original.copy(
                    task = fields["task"] as String? ?: original.task,
                    status = fields["status"] as Boolean? ?: original.status,
                    updated_at = updated.updated_at
                )
                (updated.updated_at >= original.updated_at) shouldBe true
                snapshot() shouldBe before + (id to updated)
            }
        }

        test("P5 PATCH returns 400 for a missing id and 404 for an unknown id without changing any Todo") {
            seedOthers()
            val before = snapshot()
            val unknownId = oneOf(Arb.long(), Arb.element(Long.MIN_VALUE, Long.MAX_VALUE, -1L))
                .filter { it !in before }
            checkAll(ITERATIONS, patchFields, unknownId) { fields, id ->
                client().patch().send(fields).expectStatus().isBadRequest.expectBody().returnResult()
                snapshot() shouldBe before
                client().patch().send(fields + ("id" to id)).expectStatus().isNotFound.expectBody().returnResult()
                snapshot() shouldBe before
            }
        }

        test("P6 Pages contain every matching Todo exactly once in descending id order") {
            checkAll(ITERATIONS, Arb.list(Arb.boolean(), 0..30), Arb.int(1..10), Arb.boolean()) { statuses, size, status ->
                todoRepository.deleteAll()
                statuses.forEachIndexed { index, value -> insert("Task $index", value) }
                val expected = snapshot().values.filter { it.status == status }.sortedByDescending { it.id }
                val actual = mutableListOf<Todo>()
                for (page in 0..expected.size) {
                    val items = client().get().uri("/todos?page={page}&size={size}&status={status}", page, size, status)
                        .exchange().expectStatus().isOk
                        .expectBody<List<Todo>>().returnResult().responseBody.shouldNotBeNull()
                    (items.size <= size) shouldBe true
                    if (items.isEmpty()) break
                    actual.addAll(items)
                }
                actual shouldBe expected
            }
        }

        test("P7 Arbitrary query parameters and path ids never cause a server error") {
            checkAll(ITERATIONS, parameter, parameter, parameter, parameter) { page, size, status, id ->
                client().get().uri("/todos?page={page}", page).exchange().expectNoServerError()
                client().get().uri("/todos?size={size}", size).exchange().expectNoServerError()
                client().get().uri("/todos?status={status}", status).exchange().expectNoServerError()
                client().get().uri("/todos?page={page}&size={size}&status={status}", page, size, status)
                    .exchange().expectNoServerError()
                client().get().uri("/todos/{id}", id).exchange().expectNoServerError()
                client().delete().uri("/todos/{id}", id).exchange().expectNoServerError()
            }
        }

        test("P8 DELETE removes only the target and subsequent GET and DELETE return 404") {
            seedOthers()
            checkAll(ITERATIONS, validText, Arb.boolean()) { task, status ->
                val id = insert(task, status)
                val before = snapshot()
                client().delete().uri("/todos/{id}", id).exchange().expectStatus().isNoContent.expectBody().isEmpty()
                client().get().uri("/todos/{id}", id).exchange().expectStatus().isNotFound.expectBody().returnResult()
                client().delete().uri("/todos/{id}", id).exchange().expectStatus().isNotFound.expectBody().returnResult()
                snapshot() shouldBe before - id
            }
        }
    }

    private suspend fun seedOthers() {
        TodoTestUtils.createRandomList(3, 1).forEach { todoRepository.save(it) }
    }

    private suspend fun insert(task: String, status: Boolean): Long =
        todoRepository.save(Todo.create(task, status, Instant.now())).id.shouldNotBeNull()

    private suspend fun snapshot() = todoRepository.findAll().toList().associateBy { it.id.shouldNotBeNull() }

    private fun WebTestClient.RequestBodyUriSpec.send(fields: Map<String, Any?>) =
        uri("/todos").contentType(APPLICATION_JSON).bodyValue(fields).exchange()

    private fun WebTestClient.ResponseSpec.todo() =
        expectBody<Todo>().returnResult().responseBody.shouldNotBeNull()

    private fun WebTestClient.ResponseSpec.expectNoServerError() {
        expectBody().returnResult().status.is5xxServerError shouldBe false
    }
}
