package com.sennproject.springbootwebfluxkotlincoroutine.utils

import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import net.datafaker.Faker
import java.time.LocalDateTime

class TodoTestUtils {
    companion object {
        fun createRandomList(amount: Long, trueAmount: Int): List<Todo> {
            val faker = Faker()
            return (1..amount).map { index ->
                Todo.create(faker.starTrek().character(), index <= trueAmount, LocalDateTime.now())
            }
        }
    }
}
