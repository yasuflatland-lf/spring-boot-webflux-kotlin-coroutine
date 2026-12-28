package com.sennproject.springbootwebfluxkotlincoroutine.handlers

import io.swagger.v3.oas.annotations.media.Schema

/**
 * @author Yasuyuki Takeo
 */
data class CreateTodoRequest(
    @Schema(example = "Buy a milk")
    val task: String? = null,

    @Schema(example = "false")
    val status: Boolean? = null
)

/**
 * @author Yasuyuki Takeo
 */
data class EditTodoRequest(
    @Schema(example = "1")
    val id: Long? = null,

    @Schema(example = "Buy a milk")
    val task: String? = null,

    @Schema(example = "false")
    val status: Boolean? = null
)
