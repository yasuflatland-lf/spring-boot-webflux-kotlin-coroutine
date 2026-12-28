package com.sennproject.springbootwebfluxkotlincoroutine.models

/**
 * @author Yasuyuki Takeo
 */
object TodoTask {
    const val MAX_LENGTH = 1000

    /** Returns [raw] unchanged when it satisfies the rules, otherwise throws [InvalidTodoException]. */
    fun validated(raw: String?): String = when {
        raw == null -> throw InvalidTodoException("task is required")
        raw.isBlank() -> throw InvalidTodoException("task must not be blank")
        raw.length > MAX_LENGTH -> throw InvalidTodoException("task must be at most $MAX_LENGTH characters")
        '\u0000' in raw -> throw InvalidTodoException("task must not contain NUL")
        raw.codePoints().anyMatch { it in 0xd800..0xdfff } ->
            throw InvalidTodoException("task must not contain unpaired surrogates")
        else -> raw
    }
}
