package com.sennproject.springbootwebfluxkotlincoroutine.models

import io.swagger.v3.oas.annotations.media.Schema
import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Table
import java.time.Clock
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * @author Yasuyuki Takeo
 */
@Table("todos")
data class Todo(
    @Id
    @Schema(example = "null")
    var id: Long? = null,

    @Schema(example = "Buy a milk")
    var task: String? = "",

    @Schema(example = "false")
    var status: Boolean? = false,

    val created_at: LocalDateTime = LocalDateTime.now(),
    var updated_at: LocalDateTime = LocalDateTime.now()
) {
    companion object {
        fun create(task: String, status: Boolean, now: LocalDateTime): Todo = Todo(
            id = null,
            task = TodoTask.validated(task),
            status = status,
            created_at = now,
            updated_at = now
        )
    }

    fun edited(task: String?, status: Boolean?, now: LocalDateTime): Todo = copy(
        task = task?.let { TodoTask.validated(it) } ?: this.task,
        status = status ?: this.status,
        updated_at = now
    )
}

fun Clock.nowMicros(): LocalDateTime = LocalDateTime.now(this).truncatedTo(ChronoUnit.MICROS)
