package com.sennproject.springbootwebfluxkotlincoroutine.routers

import com.sennproject.springbootwebfluxkotlincoroutine.handlers.CreateTodoRequest
import com.sennproject.springbootwebfluxkotlincoroutine.handlers.EditTodoRequest
import com.sennproject.springbootwebfluxkotlincoroutine.handlers.ErrorResponse
import com.sennproject.springbootwebfluxkotlincoroutine.handlers.TodoCommandHandler
import com.sennproject.springbootwebfluxkotlincoroutine.handlers.TodoQueryHandler
import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.parameters.RequestBody
import io.swagger.v3.oas.annotations.responses.ApiResponse
import org.springdoc.core.annotations.RouterOperation
import org.springdoc.core.annotations.RouterOperations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.MediaType.APPLICATION_JSON_VALUE
import org.springframework.web.bind.annotation.RequestMethod
import org.springframework.web.reactive.function.server.coRouter

/**
 * @author Yasuyuki Takeo
 */
@Configuration
class TodoRoutes {

    // https://springdoc.org/#spring-webfluxwebmvc-fn-with-functional-endpoints
    // https://tech.uzabase.com/entry/2021/01/13/150022
    // https://github.com/spring-projects/spring-framework/issues/25938
    // https://github.dev/springdoc/springdoc-openapi/blob/master/springdoc-openapi-webflux-core/src/test/java/test/org/springdoc/api/app90/book/BookRouter.java
    @Bean
    @RouterOperations(
        RouterOperation(
            path = "/todos/{id}",
            method = [RequestMethod.GET],
            beanClass = TodoQueryHandler::class,
            beanMethod = "findById",
            operation = Operation(
                operationId = "findById",
                summary = "Find a todo by id",
                tags = ["Todos"],
                parameters = [
                    Parameter(
                        `in` = ParameterIn.PATH,
                        name = "id",
                        required = true,
                        description = "Todo ID",
                        schema = Schema(type = "integer", format = "int64")
                    ),
                ],
                responses = [
                    ApiResponse(
                        responseCode = "200",
                        description = "Todo found",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = Todo::class)
                        )]
                    ),
                    ApiResponse(
                        responseCode = "400",
                        description = "Invalid request",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = ErrorResponse::class)
                        )]
                    ),
                    ApiResponse(
                        responseCode = "404",
                        description = "Todo not found",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = ErrorResponse::class)
                        )]
                    ),
                ]
            )
        ),
        RouterOperation(
            path = "/todos",
            method = [RequestMethod.GET],
            beanClass = TodoQueryHandler::class,
            beanMethod = "findAllByStatus",
            operation = Operation(
                operationId = "findAllByStatus",
                summary = "Find all todos by status",
                tags = ["Todos"],
                parameters = [
                    Parameter(
                        `in` = ParameterIn.QUERY,
                        name = "status",
                        description = "Completion status. If omitted, returns incomplete todos.",
                        schema = Schema(type = "boolean", defaultValue = "false")
                    ),
                    Parameter(
                        `in` = ParameterIn.QUERY,
                        name = "page",
                        description = "Zero-based page number",
                        schema = Schema(type = "integer", defaultValue = "0", minimum = "0")
                    ),
                    Parameter(
                        `in` = ParameterIn.QUERY,
                        name = "size",
                        description = "Number of todos per page",
                        schema = Schema(type = "integer", defaultValue = "10", minimum = "1", maximum = "100")
                    ),
                ],
                responses = [
                    ApiResponse(
                        responseCode = "200",
                        description = "Matching todos",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            array = ArraySchema(schema = Schema(implementation = Todo::class))
                        )]
                    ),
                    ApiResponse(
                        responseCode = "400",
                        description = "Invalid request",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = ErrorResponse::class)
                        )]
                    ),
                ]
            )
        ),
        RouterOperation(
            path = "/todos",
            method = [RequestMethod.POST],
            beanClass = TodoCommandHandler::class,
            beanMethod = "create",
            operation = Operation(
                operationId = "create",
                summary = "Add a todo",
                tags = ["Todos"],
                requestBody = RequestBody(
                    required = true,
                    content = [Content(
                        mediaType = APPLICATION_JSON_VALUE,
                        schema = Schema(implementation = CreateTodoRequest::class)
                    )]
                ),
                responses = [
                    ApiResponse(
                        responseCode = "201",
                        description = "Todo created",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = Todo::class)
                        )]
                    ),
                    ApiResponse(
                        responseCode = "400",
                        description = "Invalid request",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = ErrorResponse::class)
                        )]
                    ),
                ]
            )
        ),
        RouterOperation(
            path = "/todos",
            method = [RequestMethod.PATCH],
            beanClass = TodoCommandHandler::class,
            beanMethod = "update",
            operation = Operation(
                operationId = "update",
                summary = "Edit a todo",
                tags = ["Todos"],
                requestBody = RequestBody(
                    required = true,
                    content = [Content(
                        mediaType = APPLICATION_JSON_VALUE,
                        schema = Schema(implementation = EditTodoRequest::class)
                    )]
                ),
                responses = [
                    ApiResponse(
                        responseCode = "200",
                        description = "Todo updated",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = Todo::class)
                        )]
                    ),
                    ApiResponse(
                        responseCode = "400",
                        description = "Invalid request",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = ErrorResponse::class)
                        )]
                    ),
                    ApiResponse(
                        responseCode = "404",
                        description = "Todo not found",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = ErrorResponse::class)
                        )]
                    ),
                ]
            )
        ),
        RouterOperation(
            path = "/todos/{id}",
            method = [RequestMethod.DELETE],
            beanClass = TodoCommandHandler::class,
            beanMethod = "delete",
            operation = Operation(
                operationId = "delete",
                summary = "Delete a todo by id",
                tags = ["Todos"],
                parameters = [
                    Parameter(
                        `in` = ParameterIn.PATH,
                        name = "id",
                        required = true,
                        description = "Todo ID",
                        schema = Schema(type = "integer", format = "int64")
                    ),
                ],
                responses = [
                    // An empty Content prevents springdoc from inferring a response body.
                    ApiResponse(responseCode = "204", description = "Todo deleted", content = [Content()]),
                    ApiResponse(
                        responseCode = "400",
                        description = "Invalid request",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = ErrorResponse::class)
                        )]
                    ),
                    ApiResponse(
                        responseCode = "404",
                        description = "Todo not found",
                        content = [Content(
                            mediaType = APPLICATION_JSON_VALUE,
                            schema = Schema(implementation = ErrorResponse::class)
                        )]
                    ),
                ]
            )
        ),
    )
    fun router(commands: TodoCommandHandler, queries: TodoQueryHandler) = coRouter {
        GET("/todos/{id}", queries::findById)
        GET("/todos", queries::findAllByStatus)
        POST("/todos", commands::create)
        PATCH("/todos", commands::update)
        DELETE("/todos/{id}", commands::delete)
    }
}

