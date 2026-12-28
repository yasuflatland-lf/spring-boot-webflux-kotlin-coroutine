package com.sennproject.springbootwebfluxkotlincoroutine.handlers

import com.sennproject.springbootwebfluxkotlincoroutine.models.InvalidTodoException
import com.sennproject.springbootwebfluxkotlincoroutine.models.TodoNotFoundException
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.web.reactive.function.server.ServerRequest
import org.springframework.web.reactive.function.server.ServerResponse
import org.springframework.web.reactive.function.server.bodyValueAndAwait
import org.springframework.web.server.ServerWebInputException

/**
 * @author Yasuyuki Takeo
 */
data class ErrorResponse(val message: String)

suspend fun respondingErrors(block: suspend () -> ServerResponse): ServerResponse = try {
    block()
} catch (e: InvalidTodoException) {
    errorResponse(HttpStatus.BAD_REQUEST, e.message.orEmpty())
} catch (_: ServerWebInputException) {
    errorResponse(HttpStatus.BAD_REQUEST, "request is malformed")
} catch (e: TodoNotFoundException) {
    errorResponse(HttpStatus.NOT_FOUND, e.message.orEmpty())
}

private suspend fun errorResponse(status: HttpStatus, message: String): ServerResponse =
    ServerResponse.status(status).contentType(APPLICATION_JSON).bodyValueAndAwait(ErrorResponse(message))

fun ServerRequest.todoId(): Long =
    pathVariable("id").toLongOrNull() ?: throw InvalidTodoException("id must be an integer")
