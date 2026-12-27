package com.sennproject.springbootwebfluxkotlincoroutine.models

/**
 * @author Yasuyuki Takeo
 */
class InvalidTodoException(message: String) : RuntimeException(message)

/**
 * @author Yasuyuki Takeo
 */
class TodoNotFoundException(val id: Long) : RuntimeException("Todo $id does not exist")
