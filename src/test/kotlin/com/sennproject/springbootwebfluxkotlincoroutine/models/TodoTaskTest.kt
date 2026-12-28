package com.sennproject.springbootwebfluxkotlincoroutine.models

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

/**
 * @author Yasuyuki Takeo
 */
class TodoTaskTest : FunSpec({
    fun assertInvalid(raw: String?, message: String) {
        shouldThrow<InvalidTodoException> { TodoTask.validated(raw) }.message shouldBe message
    }

    test("null is missing") {
        assertInvalid(null, "task is required")
    }

    test("empty and whitespace-only tasks are blank") {
        assertInvalid("", "task must not be blank")
        assertInvalid(" \t\n", "task must not be blank")
    }

    test("1000 characters are allowed but 1001 are too long") {
        val task = "a".repeat(1000)
        TodoTask.validated(task) shouldBe task
        assertInvalid(task + "a", "task must be at most 1000 characters")
    }

    test("NUL is rejected both inside a task and on its own") {
        assertInvalid("a\u0000b", "task must not contain NUL")
        assertInvalid("\u0000", "task must not contain NUL")
    }

    test("unpaired surrogates are rejected") {
        val message = "task must not contain unpaired surrogates"
        assertInvalid("\uD800", message)
        assertInvalid("a\uDC00b", message)
        assertInvalid("\uDC00\uD800", message)
    }

    test("a valid surrogate pair is preserved") {
        val task = "😀"
        TodoTask.validated(task) shouldBe task
    }

    test("blank takes precedence over length and length takes precedence over NUL") {
        assertInvalid(" ".repeat(1001), "task must not be blank")
        assertInvalid("a".repeat(1000) + '\u0000', "task must be at most 1000 characters")
    }

    test("surrounding whitespace is preserved") {
        val task = "  Buy a milk \t"
        TodoTask.validated(task) shouldBe task
    }
})
