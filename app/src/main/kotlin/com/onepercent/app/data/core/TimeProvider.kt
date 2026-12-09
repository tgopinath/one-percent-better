package com.onepercent.app.data.core

import com.onepercent.domain.logic.DayClock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** The single place the app asks for "now". Reads the zone every time, so zone changes apply at once. */
interface TimeProvider {
    fun now(): Instant
    fun zone(): ZoneId
    fun today(): LocalDate = DayClock.localDate(now(), zone())
    fun localTime(): LocalTime = DayClock.localTime(now(), zone())
}

@Singleton
class SystemTimeProvider @Inject constructor() : TimeProvider {
    override fun now(): Instant = Instant.now()
    override fun zone(): ZoneId = ZoneId.systemDefault()
}
