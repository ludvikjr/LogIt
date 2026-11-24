package com.logit.backend.auth.persistence

import com.logit.backend.common.persistence.AssignedIdEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

/** `user_role` code list (data-model.md `user_role`); rows are created by the changelog. */
@Entity
@Table(name = "user_role")
class UserRole(
    id: UUID,

    @Column(name = "name", nullable = false, unique = true, length = 32)
    var name: String,
) : AssignedIdEntity(id)

interface UserRoleRepository : JpaRepository<UserRole, UUID> {
    fun findByName(name: String): UserRole?
}

fun UserRoleRepository.require(role: Role): UserRole =
    findByName(role.name) ?: error("Role ${role.name} is missing in user_role")
