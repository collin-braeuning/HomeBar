package com.homebar.catalog

/** Where a full-screen message goes across the content: [offset] from the leading edge, and [width]. */
data class MessagePlacement(val offset: Float, val width: Float)

/**
 * REC-067: a message stays wholly on one side of a hinge, the wider one, or the leading one when they
 * are equal. The fold is in content coordinates (SHL-026), x = 0 being the leading edge. With no fold,
 * or one outside the content (SHL-023), it has the full width. No side is too narrow to be taken.
 */
fun messagePlacement(contentWidth: Float, foldMinX: Float?, foldMaxX: Float?): MessagePlacement {
  if (foldMinX == null || foldMaxX == null || foldMaxX <= 0f || foldMinX >= contentWidth) {
    return MessagePlacement(0f, contentWidth)
  }
  // A fold can cover an edge of the content, or all of it, and no side is narrower than nothing.
  val leading = foldMinX.coerceAtLeast(0f)
  val trailing = (contentWidth - foldMaxX).coerceAtLeast(0f)
  return if (trailing > leading) {
    MessagePlacement(foldMaxX, trailing)
  } else {
    MessagePlacement(0f, leading)
  }
}
