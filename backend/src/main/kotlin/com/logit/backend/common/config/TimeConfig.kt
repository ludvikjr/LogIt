package com.logit.backend.common.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class TimeConfig {
    /** All time-dependent rules read the time from this clock, so tests can control it. */
    @Bean
    fun clock(): Clock = Clock.systemUTC()
}
