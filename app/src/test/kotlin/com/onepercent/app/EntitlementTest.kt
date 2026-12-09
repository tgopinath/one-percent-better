package com.onepercent.app

import com.onepercent.app.data.prefs.Settings
import com.onepercent.domain.model.Entitlement
import com.onepercent.domain.model.Plan
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [35])
class EntitlementTest {
    private val now = Instant.parse("2026-12-08T00:00:00Z")

    @Test fun `free by default and expired plans are not premium`() {
        assertFalse(Settings().isPremium(now))
        assertFalse(Settings(entitlement = Entitlement(Plan.ANNUAL, now.minusSeconds(1))).isPremium(now))
        assertTrue(Settings(entitlement = Entitlement(Plan.ANNUAL, now.plusSeconds(3600))).isPremium(now))
    }

    @Test fun `entitlement persists in settings`() = runBlocking {
        val g = TestGraph()
        g.settings.setEntitlement(Entitlement(Plan.MONTHLY, now.plusSeconds(86400), serverVerified = true))
        val s = g.settings.current()
        assertTrue(s.entitlement.serverVerified)
        assertTrue(s.isPremium(now))
        g.settings.setEntitlement(Entitlement())
        assertFalse(g.settings.current().isPremium(now))
    }
}
