package com.sennproject.springbootwebfluxkotlincoroutine.models

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.time.Clock
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

/**
 * @author Yasuyuki Takeo
 */
class TodoTest : FunSpec({
    val created = LocalDateTime.of(2026, 1, 2, 3, 4)
    val now = created.plusHours(1)

    test("create sets the supplied values and both timestamps without an id") {
        val todo = Todo.create(" Buy a milk ", true, now)
        todo.id shouldBe null
        todo.task shouldBe " Buy a milk "
        todo.status shouldBe true
        todo.created_at shouldBe now
        todo.updated_at shouldBe now
    }

    test("create rejects an invalid task") {
        shouldThrow<InvalidTodoException> { Todo.create("", false, now) }
            .message shouldBe "task must not be blank"
    }

    test("edited preserves omitted values, id and creation time without mutating the receiver") {
        val todo = Todo(42L, "Original", true, created, created)
        val original = todo.copy()

        todo.edited(null, null, now) shouldBe original.copy(updated_at = now)
        todo.edited(" New ", null, now) shouldBe original.copy(task = " New ", updated_at = now)
        todo.edited(null, false, now) shouldBe original.copy(status = false, updated_at = now)
        todo.edited("New", false, now) shouldBe original.copy(task = "New", status = false, updated_at = now)
        todo shouldBe original
    }

    test("edited rejects an invalid task without changing the receiver") {
        val todo = Todo.create("Original", true, created)
        val original = todo.copy()
        shouldThrow<InvalidTodoException> { todo.edited(" ", false, now) }
            .message shouldBe "task must not be blank"
        todo shouldBe original
    }

    test("nowMicros truncates nanoseconds in the clock's time zone") {
        val clock = Clock.fixed(Instant.parse("2026-01-02T03:04:05.123456789Z"), ZoneOffset.ofHours(9))
        clock.nowMicros() shouldBe LocalDateTime.of(2026, 1, 2, 12, 4, 5, 123456000)
    }
})
