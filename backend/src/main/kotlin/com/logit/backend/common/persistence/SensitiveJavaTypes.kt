package com.logit.backend.common.persistence

import org.hibernate.type.descriptor.java.BigDecimalJavaType
import org.hibernate.type.descriptor.java.IntegerJavaType
import org.hibernate.type.descriptor.java.LocalDateJavaType
import org.hibernate.type.descriptor.java.StringJavaType
import java.math.BigDecimal
import java.time.LocalDate

/*
 * Java types for columns with health-related or personal values (constitution III, 002 research R6).
 * They behave like the standard Hibernate types, but their loggable representation is masked, so
 * the values never appear in logs, even with Hibernate parameter binding logged at TRACE.
 */

private const val MASK = "***"

class SensitiveLocalDateJavaType : LocalDateJavaType() {
    override fun extractLoggableRepresentation(value: LocalDate?): String = MASK
}

class SensitiveIntegerJavaType : IntegerJavaType() {
    override fun extractLoggableRepresentation(value: Int?): String = MASK
}

class SensitiveBigDecimalJavaType : BigDecimalJavaType() {
    override fun extractLoggableRepresentation(value: BigDecimal?): String = MASK
}

class SensitiveStringJavaType : StringJavaType() {
    override fun extractLoggableRepresentation(value: String?): String = MASK
}
