package com.duebook.app

import com.duebook.app.ui.components.DueBookNotification
import com.duebook.app.ui.components.DueBookNotifier
import com.duebook.app.ui.components.NotificationTone
import com.duebook.app.ui.theme.DueBookMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DueBookNotifierTest {

    @Test
    fun `show emits trimmed notification with expected tone and duration`() {
        val notifier = DueBookNotifier()

        notifier.show("  Account created  ", NotificationTone.Success)
        val first = notifier.current.value
        assertNotNull(first)
        assertEquals("Account created", first!!.message)
        assertEquals(NotificationTone.Success, first.tone)
        assertEquals(DueBookNotification.DEFAULT_DURATION_MILLIS, first.durationMillis)

        notifier.error("Something failed")
        val second = notifier.current.value
        assertNotNull(second)
        assertEquals("Something failed", second!!.message)
        assertEquals(NotificationTone.Error, second.tone)
        assertEquals(DueBookNotification.ERROR_DURATION_MILLIS, second.durationMillis)
        assertTrue(second.id > first.id)
    }

    @Test
    fun `blank messages are ignored and dismiss respects notification id`() {
        val notifier = DueBookNotifier()

        notifier.show("   ")
        assertNull(notifier.current.value)

        notifier.info("Entry deleted")
        val active = notifier.current.value!!

        // Dismissing a stale id must not clear the newer notification.
        notifier.dismiss(active.id - 1L)
        assertNotNull(notifier.current.value)

        // Dismissing matching id clears active notification.
        notifier.dismiss(active.id)
        assertNull(notifier.current.value)

        notifier.warning("Retry later")
        assertNotNull(notifier.current.value)
        notifier.dismiss()
        assertNull(notifier.current.value)
    }

    @Test
    fun `notification motion durations are clearly perceptible`() {
        assertTrue(DueBookMotion.NOTIF_ENTER_DURATION_MS >= 380)
        assertTrue(DueBookMotion.NOTIF_ENTER_FADE_MS >= 280)
        assertTrue(DueBookMotion.NOTIF_EXIT_DURATION_MS >= 320)
        assertTrue(DueBookMotion.NOTIF_EXIT_FADE_MS >= 240)
        assertTrue(DueBookMotion.NOTIF_EXIT_FADE_DELAY_MS > 0)
    }
}
