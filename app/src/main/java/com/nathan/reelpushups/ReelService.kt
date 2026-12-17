package com.nathan.reelpushups

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent

class ReelService : AccessibilityService() {
    private var inIg = false
    private var lastCount = 0L
    private var session = 0

    // Instagram ändert diese IDs manchmal. Falls nichts gezählt wird, hier anpassen.
    private val reelIds = listOf(
        "com.instagram.android:id/clips_viewer_view_pager",
        "com.instagram.android:id/root_clips_layout",
        "com.instagram.android:id/clips_swipe_refresh_container"
    )

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        val pkg = e.packageName?.toString() ?: return
        if (pkg == "com.instagram.android") {
            if (!inIg) { inIg = true; session = 0 }
            if (e.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED && inReels(e)) {
                val now = SystemClock.elapsedRealtime()
                if (now - lastCount > 900) {
                    lastCount = now; session++; Store.addReel(this)
                }
            }
        } else if (inIg && e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            pkg != "com.android.systemui" && pkg != packageName &&
            !pkg.contains("inputmethod") && !pkg.contains("keyboard")) {
            inIg = false
            if (session > 0) {
                val s = Store.state(this)
                Notif.show(this, "Instagram verlassen",
                    "$session Reels diese Runde. Heute noch ${s.left} Liegestütze offen 💪", 1)
            }
        }
    }

    private fun inReels(e: AccessibilityEvent): Boolean {
        val id = e.source?.viewIdResourceName
        if (id != null && id.contains("clips")) return true
        val root = rootInActiveWindow ?: return false
        return reelIds.any { root.findAccessibilityNodeInfosByViewId(it).isNotEmpty() }
    }

    override fun onInterrupt() {}
}
