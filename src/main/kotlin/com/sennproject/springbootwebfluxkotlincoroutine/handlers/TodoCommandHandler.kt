package com.sennproject.springbootwebfluxkotlincoroutine.handlers

import com.sennproject.springbootwebfluxkotlincoroutine.models.InvalidTodoException
import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import com.sennproject.springbootwebfluxkotlincoroutine.models.TodoNotFoundException
import com.sennproject.springbootwebfluxkotlincoroutine.models.TodoTask
import com.sennproject.springbootwebfluxkotlincoroutine.models.nowMicros
import com.sennproject.springbootwebfluxkotlincoroutine.repositories.TodoRepository
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.server.*
import org.springframework.web.reactive.function.server.ServerResponse.ok
import java.net.URI
import java.time.Clock

/**
 * @author Yasuyuki Takeo
 */
@Component
class TodoCommandHandler(
    private val repository: TodoRepository,
    private val clock: Clock
) {
    companion object {
        private val log: Logger = LoggerFactory.getLogger(TodoCommandHandler::class.java)
    }

    suspend fun create(request: ServerRequest): ServerResponse = respondingErrors {
        val body = request.awaitBodyOrNull<CreateTodoRequest>() ?: CreateTodoRequest()
        val task = TodoTask.validated(body.task)
        val saved = repository.save(Todo.create(task, body.status ?: false, clock.nowMicros()))
        ServerResponse.created(URI.create("/todos/${saved.id}"))
            .contentType(APPLICATION_JSON)
            .bodyValueAndAwait(saved)
    }.also { logClientError(request, it) }

    suspend fun update(request: ServerRequest): ServerResponse = respondingErrors {
        val body = request.awaitBodyOrNull<EditTodoRequest>() ?: EditTodoRequest()
        val id = body.id ?: throw InvalidTodoException("id is required")
        if (body.task == null && body.status == null) {
            throw InvalidTodoException("task or status is required")
        }

        val found = repository.findById(id) ?: throw TodoNotFoundException(id)
        val edited = found.edited(body.task, body.status, clock.nowMicros())
        if (repository.updateContent(id, edited.task, edited.status, edited.updated_at) == 0) {
            throw TodoNotFoundException(id)
        }
        ok().contentType(APPLICATION_JSON).bodyValueAndAwait(edited)
    }.also { logClientError(request, it) }

    suspend fun delete(request: ServerRequest): ServerResponse = respondingErrors {
        val id = request.todoId()
        if (repository.removeById(id) == 0) throw TodoNotFoundException(id)
        ServerResponse.noContent().buildAndAwait()
    }.also { logClientError(request, it) }

    private fun logClientError(request: ServerRequest, response: ServerResponse) {
        val status = response.statusCode()
        if (status.is4xxClientError) {
            log.debug("{} {} {}", request.method(), request.path(), status.value())
        }
    }
}
