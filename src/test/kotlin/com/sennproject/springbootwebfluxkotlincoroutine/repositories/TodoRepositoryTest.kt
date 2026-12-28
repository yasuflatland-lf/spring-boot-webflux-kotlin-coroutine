package com.sennproject.springbootwebfluxkotlincoroutine.repositories

import com.sennproject.springbootwebfluxkotlincoroutine.IntegrationSpec
import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.property.Arb
import io.kotest.property.arbitrary.javaInstant
import io.kotest.property.arbitrary.map
import io.kotest.property.checkAll
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.TimeZone

class TodoRepositoryTest : IntegrationSpec() {
    init {
        test("TIMESTAMPTZ preserves independent instants at microsecond precision") {
            val range = Instant.parse("0001-01-01T00:00:00Z")..Instant.parse("9999-12-31T23:59:59.999999Z")
            val instants = Arb.javaInstant(range).map { it.truncatedTo(ChronoUnit.MICROS) }

            checkAll(50, instants, instants) { createdAt, updatedAt ->
                val saved = todoRepository.save(Todo(null, "test", false, createdAt, updatedAt))
                val result = todoRepository.findById(saved.id!!).shouldNotBeNull()

                result shouldBe saved
                result.created_at shouldBe createdAt
                result.updated_at shouldBe updatedAt
            }
        }

        test("GET returns the same UTC timestamps in Asia/Tokyo and UTC") {
            val original = TimeZone.getDefault()
            val timestamp = "2026-12-28T01:02:03.123456Z"
            try {
                TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
                val saved = todoRepository.save(Todo.create("test", false, Instant.parse(timestamp)))

                fun expectTimestamps() {
                    client().get().uri("/todos/${saved.id}").exchange().expectStatus().isOk
                        .expectBody()
                        .jsonPath("$.created_at").isEqualTo(timestamp)
                        .jsonPath("$.updated_at").isEqualTo(timestamp)
                }

                expectTimestamps()
                TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
                expectTimestamps()
            } finally {
                TimeZone.setDefault(original)
            }
        }
    }
}
