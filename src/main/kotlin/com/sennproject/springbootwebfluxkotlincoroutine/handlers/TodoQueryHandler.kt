package com.sennproject.springbootwebfluxkotlincoroutine.handlers

import com.sennproject.springbootwebfluxkotlincoroutine.models.InvalidTodoException
import com.sennproject.springbootwebfluxkotlincoroutine.models.TodoNotFoundException
import com.sennproject.springbootwebfluxkotlincoroutine.repositories.TodoRepository
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.server.ServerRequest
import org.springframework.web.reactive.function.server.ServerResponse
import org.springframework.web.reactive.function.server.ServerResponse.ok
import org.springframework.web.reactive.function.server.bodyAndAwait
import org.springframework.web.reactive.function.server.bodyValueAndAwait

/**
 * @author Yasuyuki Takeo
 */
@Component
class TodoQueryHandler(private val repository: TodoRepository) {
    companion object {
        const val MAX_PAGE_SIZE = 100
    }

    suspend fun findAllByStatus(request: ServerRequest): ServerResponse = respondingErrors {
        val status = request.statusParam()
        val page = request.intParam(
            "page", 0, 0..Int.MAX_VALUE, "page must be an integer of 0 or more"
        )
        val size = request.intParam(
            "size", 10, 1..MAX_PAGE_SIZE, "size must be an integer from 1 to $MAX_PAGE_SIZE"
        )
        val paging = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))
        val todos = repository.findAllByStatusEquals(status, paging)
        ok().contentType(APPLICATION_JSON).bodyAndAwait(todos)
    }

    suspend fun findById(request: ServerRequest): ServerResponse = respondingErrors {
        val id = request.todoId()
        val todo = repository.findById(id) ?: throw TodoNotFoundException(id)
        ok().contentType(APPLICATION_JSON).bodyValueAndAwait(todo)
    }
}

private fun ServerRequest.statusParam(): Boolean {
    val status = queryParam("status").orElse("false")
    return status.lowercase().toBooleanStrictOrNull()
        ?: throw InvalidTodoException("status must be true or false")
}

private fun ServerRequest.intParam(name: String, default: Int, range: IntRange, message: String): Int {
    val value = queryParam(name).orElse(null) ?: return default
    return value.toIntOrNull()?.takeIf { it in range } ?: throw InvalidTodoException(message)
}
