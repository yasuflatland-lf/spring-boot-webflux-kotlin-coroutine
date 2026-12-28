package com.sennproject.springbootwebfluxkotlincoroutine.routers

import com.sennproject.springbootwebfluxkotlincoroutine.handlers.TodoCommandHandler
import com.sennproject.springbootwebfluxkotlincoroutine.handlers.TodoQueryHandler
import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.parameters.RequestBody
import org.springdoc.core.annotations.RouterOperation
import org.springdoc.core.annotations.RouterOperations
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.MediaType.APPLICATION_JSON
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
            operation = Operation(
                operationId = "getTodoById",
                summary = "Find a todo by id",
                tags = ["Todos"],
                parameters = [
                    Parameter(`in` = ParameterIn.PATH, name = "id", description = "id"),
                ]
            )
        ),
        RouterOperation(
            path = "/todos",
            method = [RequestMethod.GET],
            operation = Operation(
                operationId = "findAllByStatus",
                summary = "Find all todos by status",
                tags = ["Todos"],
                parameters = [
                    Parameter(`in` = ParameterIn.QUERY, name = "status", description = "status", example = "false"),
                    Parameter(`in` = ParameterIn.QUERY, name = "page", description = "page", example = "0"),
                    Parameter(`in` = ParameterIn.QUERY, name = "size", description = "size", example = "10"),
                ]
            )
        ),
        RouterOperation(
            path = "/todos",
            method = [RequestMethod.POST],
            operation = Operation(
                operationId = "edit",
                summary = "Add a todo",
                tags = ["Todos"],
                requestBody = RequestBody(
                    content = [Content(
                        schema = Schema(implementation = Todo::class),
                        examples = [ExampleObject(
                            "{\n" +
                                    "  \"id\": null,\n" +
                                    "  \"task\": \"Buy a milk\",\n" +
                                    "  \"status\": false,\n" +
                                    "  \"created_at\": \"2022-07-27T22:06:30.403Z\",\n" +
                                    "  \"updated_at\": \"2022-07-27T22:06:30.403Z\"\n" +
                                    "}"
                        )]
                    )]
                )
            )
        ),
        RouterOperation(
            path = "/todos",
            method = [RequestMethod.PATCH],
            operation = Operation(
                operationId = "edit",
                summary = "Edit a todo",
                tags = ["Todos"],
                requestBody = RequestBody(
                    content = [Content(
                        schema = Schema(implementation = Todo::class),
                        examples = [ExampleObject(
                            "{\n" +
                                    "  \"id\": 1,\n" +
                                    "  \"task\": \"One more a milk\",\n" +
                                    "  \"status\": true,\n" +
                                    "  \"created_at\": \"2022-07-27T22:06:30.403Z\",\n" +
                                    "  \"updated_at\": \"2022-07-27T22:06:30.403Z\"\n" +
                                    "}"
                        )]
                    )]
                )
            )
        ),
        RouterOperation(
            path = "/todos/{id}",
            method = [RequestMethod.DELETE],
            operation = Operation(
                operationId = "delete",
                summary = "Delete a todo by id",
                tags = ["Todos"],
                parameters = [
                    Parameter(`in` = ParameterIn.PATH, name = "id", description = "id"),
                ]
            )
        ),
    )
    fun router(commands: TodoCommandHandler, queries: TodoQueryHandler) = coRouter {

        accept(APPLICATION_JSON).nest {
            GET("/todos/{id}", queries::findById)
            GET("/todos", queries::findAllByStatus)
        }
        POST("/todos", commands::create)
        PATCH("/todos", commands::update)
        DELETE("/todos/{id}", commands::delete)
    }
}

