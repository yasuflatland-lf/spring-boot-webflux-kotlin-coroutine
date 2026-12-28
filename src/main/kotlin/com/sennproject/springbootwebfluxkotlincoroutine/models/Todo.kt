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
    @Schema(example = "1")
    val id: Long? = null,

    @Schema(example = "Buy a milk")
    val task: String,

    @Schema(example = "false")
    val status: Boolean,

    val created_at: LocalDateTime,
    val updated_at: LocalDateTime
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
