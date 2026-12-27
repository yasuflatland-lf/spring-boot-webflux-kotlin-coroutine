package com.sennproject.springbootwebfluxkotlincoroutine.repositories

import com.sennproject.springbootwebfluxkotlincoroutine.models.Todo
import kotlinx.coroutines.flow.Flow
import org.springframework.data.domain.Pageable
import org.springframework.data.r2dbc.repository.Modifying
import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.repository.kotlin.CoroutineCrudRepository
import java.time.LocalDateTime

/**
 * @author Yasuyuki Takeo
 */
interface TodoRepository : CoroutineCrudRepository<Todo, Long> {
    fun findAllByStatusEquals(status: Boolean, paging: Pageable): Flow<Todo>

    @Modifying
    @Query("UPDATE todos SET task = :task, status = :status, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateContent(id: Long, task: String, status: Boolean, updatedAt: LocalDateTime): Int

    @Modifying
    @Query("DELETE FROM todos WHERE id = :id")
    suspend fun removeById(id: Long): Int
}
