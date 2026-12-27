package com.homebar.catalog

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.getAllSemanticsNodes

private val ScreenReaderTargetKey = SemanticsPropertyKey<Unit>("ScreenReaderTarget")

/** Marks what [focusScreenReaderTarget] moves to. */
internal fun SemanticsPropertyReceiver.screenReaderTarget() {
  this[ScreenReaderTargetKey] = Unit
}

/**
 * Moves the screen reader's focus to the node marked [screenReaderTarget] (FR-021). Input focus is not
 * enough where the control TalkBack was on has just gone: TalkBack goes to the top of the window and
 * does not follow. Compose offers no call for this, so it is asked of the view's own accessibility
 * nodes, which [RootForTest] is the public way to find. Does nothing with no screen reader on.
 */
internal fun View.focusScreenReaderTarget() {
  val owner = (this as? RootForTest)?.semanticsOwner ?: return
  val target =
    owner.getAllSemanticsNodes(mergingEnabled = true).firstOrNull { ScreenReaderTargetKey in it.config } ?: return
  accessibilityNodeProvider?.performAction(target.id, AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null)
}
