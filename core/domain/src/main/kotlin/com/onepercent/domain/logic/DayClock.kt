package com.onepercent.domain.logic

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Converts moments to the user's local calendar day. All daily tracking goes through here. */
object DayClock {
    fun localDate(at: Instant, zone: ZoneId): LocalDate = at.atZone(zone).toLocalDate()
    fun localTime(at: Instant, zone: ZoneId): LocalTime = at.atZone(zone).toLocalTime()
}
