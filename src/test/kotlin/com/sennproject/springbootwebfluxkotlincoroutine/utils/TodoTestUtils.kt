package com.sennproject.springbootwebfluxkotlincoroutine.utils

import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import net.datafaker.Faker
import java.time.LocalDateTime

class TodoTestUtils {
    companion object {
        suspend fun createRandomList(amount: Long, trueAmount: Int): MutableList<Todo> {
            var result = mutableListOf<Todo>()
            val faker = Faker()
            var countAmount = trueAmount.toLong()

            for (i in 1..amount) {
                val todo = Todo.create(faker.starTrek().character(), 0 < countAmount--, LocalDateTime.now())
                result.add(todo)
            }
            return result
        }
    }
}