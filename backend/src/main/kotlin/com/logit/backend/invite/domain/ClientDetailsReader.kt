package com.logit.backend.invite.domain

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.invite.persistence.ClientDetailsRepository
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDate

/**
 * The client's details entered at activation (012 data-model.md, `ClientDetails`): returned in the
 * client's profile and in the coach's client detail. The callers authorize the reader (012 research
 * R1); this class only reads.
 */
data class ClientDetailsDto(
    val email: String,
    val dateOfBirth: LocalDate,
    val heightCm: Int,
    val weightKg: BigDecimal,
    val phone: String?,
    val enteredAt: LocalDate,
) {
    /** Health-related values must never reach a log (constitution III). */
    override fun toString(): String = "ClientDetailsDto(***)"
}

@Component
class ClientDetailsReader(
    private val details: ClientDetailsRepository,
    private val properties: LogItProperties,
) {
    /** `null` when the account never went through the activation, e.g. the coach's own training (research R3). */
    @Transactional(readOnly = true)
    fun read(account: UserAccount): ClientDetailsDto? =
        details.findById(account.id).orElse(null)?.let {
            ClientDetailsDto(
                email = account.email,
                dateOfBirth = it.dateOfBirth,
                heightCm = it.heightCm,
                weightKg = it.weightKg.setScale(1),
                phone = it.phone,
                enteredAt = it.createdAt.atZone(properties.timeZone).toLocalDate(),
            )
        }
}
