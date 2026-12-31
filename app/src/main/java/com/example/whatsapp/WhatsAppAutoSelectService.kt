package com.example.whatsapp

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Holds a strictly short-lived, one-shot request to select ONLY Nakul's locked WhatsApp group
 * when the user actively taps "WhatsApp પર મોકલો" inside Preet News Paper.
 *
 * Safety invariants:
 * - Never taps any contact or group whose visible title does NOT exactly match [targetGroupLabel].
 * - Automatically expires after 20 seconds or as soon as sending completes.
 * - Never runs in the background for manual WhatsApp usage.
 */
object WhatsAppAutoSelectState {
    private const val EXPIRE_MS = 20_000L
    private const val ACTION_COOLDOWN_MS = 550L

    @Volatile
    private var armed: Boolean = false

    @Volatile
    private var targetGroupLabel: String = ""

    @Volatile
    private var armedAtMs: Long = 0L

    @Volatile
    private var searchClicked: Boolean = false

    @Volatile
    private var searchTyped: Boolean = false

    @Volatile
    private var groupRowTapped: Boolean = false

    @Volatile
    private var pickerSendTapped: Boolean = false

    @Volatile
    private var finalSendTapped: Boolean = false

    @Volatile
    private var lastActionAtMs: Long = 0L

    fun arm(groupLabel: String) {
        val clean = groupLabel.trim()
        if (clean.isEmpty()) {
            disarm()
            return
        }
        targetGroupLabel = clean
        armedAtMs = SystemClock.elapsedRealtime()
        searchClicked = false
        searchTyped = false
        groupRowTapped = false
        pickerSendTapped = false
        finalSendTapped = false
        lastActionAtMs = 0L
        armed = true
    }

    fun disarm() {
        armed = false
        targetGroupLabel = ""
        searchClicked = false
        searchTyped = false
        groupRowTapped = false
        pickerSendTapped = false
        finalSendTapped = false
    }

    internal fun activeTargetOrNull(): String? {
        if (!armed) return null
        val elapsed = SystemClock.elapsedRealtime() - armedAtMs
        if (elapsed > EXPIRE_MS || finalSendTapped) {
            disarm()
            return null
        }
        return targetGroupLabel.takeIf { it.isNotBlank() }
    }

    internal fun canActNow(): Boolean {
        val now = SystemClock.elapsedRealtime()
        return (now - lastActionAtMs) >= ACTION_COOLDOWN_MS
    }

    internal fun markActionDone() {
        lastActionAtMs = SystemClock.elapsedRealtime()
    }

    internal fun wasSearchClicked(): Boolean = searchClicked
    internal fun markSearchClicked() { searchClicked = true; markActionDone() }

    internal fun wasSearchTyped(): Boolean = searchTyped
    internal fun markSearchTyped() { searchTyped = true; markActionDone() }

    internal fun wasGroupRowTapped(): Boolean = groupRowTapped
    internal fun markGroupRowTapped() { groupRowTapped = true; markActionDone() }

    internal fun wasPickerSendTapped(): Boolean = pickerSendTapped
    internal fun markPickerSendTapped() { pickerSendTapped = true; markActionDone() }

    internal fun markFinalSendTapped() { finalSendTapped = true; markActionDone(); disarm() }

    fun isServiceEnabled(context: Context): Boolean {
        val expected = ComponentName(context, WhatsAppAutoSelectService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val comp = ComponentName.unflattenFromString(splitter.next())
            if (comp == expected) return true
        }
        return false
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

class WhatsAppAutoSelectService : AccessibilityService() {

    private val whatsappPackages = setOf("com.whatsapp", "com.whatsapp.w4b")

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val evt = event ?: return
        val pkg = evt.packageName?.toString() ?: return
        if (pkg !in whatsappPackages) return

        val target = WhatsAppAutoSelectState.activeTargetOrNull() ?: return
        if (!WhatsAppAutoSelectState.canActNow()) return

        val root = rootInActiveWindow ?: return

        val normalizedTarget = target.trim().lowercase()

        // Step 3: If we already selected the locked group and tapped the picker arrow,
        // verify we are in that EXACT group chat (or media composer preview) before tapping Send.
        if (WhatsAppAutoSelectState.wasGroupRowTapped()) {
            val sendBtn = findSendFab(root)
            if (sendBtn != null) {
                if (!WhatsAppAutoSelectState.wasPickerSendTapped()) {
                    // On the ContactPicker screen, the FAB advances straight into the selected locked group.
                    if (clickNodeOrParent(sendBtn)) {
                        WhatsAppAutoSelectState.markPickerSendTapped()
                    }
                    return
                } else {
                    // Confirm header title matches locked group before tapping final Send (prevents wrong chat).
                    val headerMatches = isInsideTargetChat(root, normalizedTarget)
                    val isMediaPreview = hasViewIdEnding(root, ":id/caption") ||
                        hasViewIdEnding(root, ":id/media_preview_send")
                    if (headerMatches || isMediaPreview) {
                        if (clickNodeOrParent(sendBtn)) {
                            WhatsAppAutoSelectState.markFinalSendTapped()
                        }
                    } else {
                        // Safety: never send in any other chat.
                        WhatsAppAutoSelectState.disarm()
                    }
                    return
                }
            }
            return
        }

        // Step 2: Check if the EXACT locked group name is already visible in the picker list.
        val exactMatchNode = findExactGroupRowTitle(root, normalizedTarget)
        if (exactMatchNode != null) {
            if (clickNodeOrParent(exactMatchNode)) {
                WhatsAppAutoSelectState.markGroupRowTapped()
            }
            return
        }

        // Step 1b: If search bar is open and we haven't typed the locked group name yet, fill it.
        if (!WhatsAppAutoSelectState.wasSearchTyped()) {
            val searchEdit = findSearchEditText(root)
            if (searchEdit != null) {
                val args = Bundle().apply {
                    putCharSequence(
                        AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                        target
                    )
                }
                if (searchEdit.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
                    WhatsAppAutoSelectState.markSearchTyped()
                }
                return
            }
        }

        // Step 1a: Otherwise click WhatsApp's search icon inside the picker so only the locked group appears.
        if (!WhatsAppAutoSelectState.wasSearchClicked()) {
            val searchBtn = findSearchButton(root)
            if (searchBtn != null && clickNodeOrParent(searchBtn)) {
                WhatsAppAutoSelectState.markSearchClicked()
            }
        }
    }

    override fun onInterrupt() {
        WhatsAppAutoSelectState.disarm()
    }

    private fun isInsideTargetChat(root: AccessibilityNodeInfo, normalizedTarget: String): Boolean {
        val headers = findNodesByIdSuffix(root, ":id/conversation_contact_name")
        if (headers.any { it.text?.toString()?.trim()?.lowercase() == normalizedTarget }) {
            return true
        }
        val toolbarTitles = findNodesByIdSuffix(root, ":id/toolbar")
        for (tb in toolbarTitles) {
            if (containsExactText(tb, normalizedTarget)) return true
        }
        return false
    }

    private fun findExactGroupRowTitle(root: AccessibilityNodeInfo, normalizedTarget: String): AccessibilityNodeInfo? {
        // Avoid matching the search EditText itself.
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val cls = node.className?.toString().orEmpty()
            val isEditable = node.isEditable || cls.contains("EditText", ignoreCase = true)
            if (!isEditable) {
                val text = node.text?.toString()?.trim()?.lowercase().orEmpty()
                val viewId = node.viewIdResourceName.orEmpty()
                val looksLikePickerTitle = viewId.endsWith(":id/contactpicker_row_name") ||
                    viewId.endsWith(":id/conversations_row_contact_name") ||
                    viewId.endsWith(":id/name") ||
                    viewId.isEmpty()
                if (text == normalizedTarget && looksLikePickerTitle && hasClickableAncestor(node)) {
                    return node
                }
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun findSearchButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val byId = findNodesByIdSuffix(root, ":id/menuitem_search")
            .firstOrNull { it.isEnabled }
        if (byId != null) return byId
        return findFirstByContentDesc(root, setOf("search", "શોધો", "खोजें"))
    }

    private fun findSearchEditText(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val byId = findNodesByIdSuffix(root, ":id/search_src_text")
            .firstOrNull { it.isEnabled }
        if (byId != null) return byId
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val cls = node.className?.toString().orEmpty()
            if (node.isEnabled && (node.isEditable || cls.contains("EditText", ignoreCase = true))) {
                val viewId = node.viewIdResourceName.orEmpty()
                if (viewId.contains("search", ignoreCase = true) ||
                    node.hintText?.toString()?.contains("search", ignoreCase = true) == true
                ) {
                    return node
                }
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun findSendFab(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val byId = findNodesByIdSuffix(root, ":id/send")
            .firstOrNull { it.isEnabled }
        if (byId != null) return byId
        val byMediaId = findNodesByIdSuffix(root, ":id/media_preview_send")
            .firstOrNull { it.isEnabled }
        if (byMediaId != null) return byMediaId
        return findFirstByContentDesc(root, setOf("send", "forward", "મોકલો", "भेजें"))
    }

    private fun findNodesByIdSuffix(root: AccessibilityNodeInfo, suffix: String): List<AccessibilityNodeInfo> {
        val out = mutableListOf<AccessibilityNodeInfo>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.viewIdResourceName?.endsWith(suffix) == true) {
                out.add(node)
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return out
    }

    private fun hasViewIdEnding(root: AccessibilityNodeInfo, suffix: String): Boolean {
        return findNodesByIdSuffix(root, suffix).isNotEmpty()
    }

    private fun containsExactText(root: AccessibilityNodeInfo, normalizedTarget: String): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.text?.toString()?.trim()?.lowercase() == normalizedTarget) return true
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return false
    }

    private fun findFirstByContentDesc(root: AccessibilityNodeInfo, labels: Set<String>): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val desc = node.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
            if (desc in labels && node.isEnabled) return node
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun hasClickableAncestor(node: AccessibilityNodeInfo): Boolean {
        var cur: AccessibilityNodeInfo? = node
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur.isClickable) return true
            cur = cur.parent
            depth++
        }
        return false
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var cur: AccessibilityNodeInfo? = node
        var depth = 0
        while (cur != null && depth < 6) {
            if (cur.isClickable && cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                return true
            }
            cur = cur.parent
            depth++
        }
        return false
    }
}
