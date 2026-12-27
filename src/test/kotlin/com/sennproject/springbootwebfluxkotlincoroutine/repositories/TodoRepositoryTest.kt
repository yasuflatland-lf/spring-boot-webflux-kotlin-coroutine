package com.sennproject.springbootwebfluxkotlincoroutine.repositories

import com.sennproject.springbootwebfluxkotlincoroutine.IntegrationSpec
import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import io.kotest.matchers.shouldBe
import java.time.LocalDateTime

class TodoRepositoryTest : IntegrationSpec() {
    init {
        // todos.created_at / updated_at are TIMESTAMPTZ while Todo maps them to LocalDateTime,
        // so the driver has to apply and strip an offset. A fixed timestamp keeps this from
        // passing on precision alone.
        test("Timestamps survive a TIMESTAMPTZ round trip") {
            val fixed = LocalDateTime.of(2026, 1, 2, 3, 4, 5)
            val todo = Todo.create("test", false, fixed)
            val saved = todoRepository.save(todo)

            val result = todoRepository.findById(saved.id!!)
            result?.created_at shouldBe fixed
            result?.updated_at shouldBe fixed
        }
    }
}
