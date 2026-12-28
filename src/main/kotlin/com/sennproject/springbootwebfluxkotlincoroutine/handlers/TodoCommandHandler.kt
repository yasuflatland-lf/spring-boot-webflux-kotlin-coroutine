package com.sennproject.springbootwebfluxkotlincoroutine.handlers

import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import com.sennproject.springbootwebfluxkotlincoroutine.repositories.TodoRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.flowOf
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.server.*
import org.springframework.web.reactive.function.server.ServerResponse.ok
import org.springframework.web.reactive.function.server.ServerResponse.status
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

    suspend fun edit(request: ServerRequest): ServerResponse = coroutineScope {
        return@coroutineScope runCatching {
            val todo = request.awaitBody<Todo>()
            // Spring Data R2DBC 4 silently no-ops an update that matches no row, so an
            // unknown id has to be rejected explicitly to keep returning 404.
            val id = todo.id
            if (id != null && !repository.existsById(id)) {
                throw NoSuchElementException("Todo id $id does not exist")
            }
            repository.save(todo)
        }.fold(
            onSuccess = {
                ok().contentType(APPLICATION_JSON).bodyAndAwait(flowOf(it));
            },
            onFailure = {
                log.error(it.message)
                status(HttpStatus.NOT_FOUND)
                    .contentType(APPLICATION_JSON)
                    .bodyAndAwait(flowOf(Todo(id = 0L, task = "", status = false)))
            }
        )
    }

    suspend fun delete(request: ServerRequest): ServerResponse = coroutineScope {
        return@coroutineScope runCatching {
            val id = request.pathVariable("id").toLong()
            repository.deleteById(id)
        }.fold(
            onSuccess = {
                ok().contentType(APPLICATION_JSON).bodyAndAwait(flowOf(it));
            },
            onFailure = {
                log.error(it.message)
                status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(APPLICATION_JSON)
                    .bodyAndAwait(flowOf(Todo(id = 0L, task = "", status = false)))
            }
        )
    }
}
