package com.sennproject.springbootwebfluxkotlincoroutine

import com.sennproject.springbootwebfluxkotlincoroutine.repositories.TodoRepository
import io.kotest.core.annotation.Isolate
import io.kotest.core.extensions.ApplyExtension
import io.kotest.core.spec.style.FunSpec
import io.kotest.extensions.spring.SpringExtension
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.ContextConfiguration
import org.springframework.test.web.reactive.server.WebTestClient

/**
 * @author Yasuyuki Takeo
 */
@ApplyExtension(SpringExtension::class)
@SpringBootTest(webEnvironment = RANDOM_PORT)
@Isolate
@ActiveProfiles("test")
@ContextConfiguration(initializers = [PostgresInitializer::class])
abstract class IntegrationSpec : FunSpec() {
    @Autowired
    protected lateinit var todoRepository: TodoRepository

    @LocalServerPort
    private var port: Int = 0

    private val webClient by lazy {
        WebTestClient.bindToServer().baseUrl("http://localhost:$port").build()
    }

    protected fun client(): WebTestClient = webClient

    init {
        beforeEach {
            todoRepository.deleteAll()
        }
    }
}
