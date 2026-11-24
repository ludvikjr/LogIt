package com.logit.backend.common.persistence

import jakarta.persistence.EntityManager
import org.springframework.transaction.annotation.Transactional

/**
 * Repository fragment that stores a new entity with `EntityManager.persist`. Entities with an
 * application-generated id would otherwise be merged by `save`, which costs an extra SELECT.
 */
interface InsertRepository<T : Any> {
    fun insert(entity: T): T
}

/**
 * Implementation picked up by Spring Data by its name (`<fragment>Impl`). `@Transactional` is on
 * the class so that the kotlin-spring plugin makes it open for the transactional proxy.
 */
@Transactional
class InsertRepositoryImpl<T : Any>(private val entityManager: EntityManager) : InsertRepository<T> {
    override fun insert(entity: T): T {
        entityManager.persist(entity)
        return entity
    }
}
