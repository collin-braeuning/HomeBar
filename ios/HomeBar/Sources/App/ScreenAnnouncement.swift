import SwiftUI

/// Something VoiceOver is told about without its focus moving (SHL-034).
struct ScreenAnnouncement: Equatable, Sendable {
  enum Politeness: Sendable {
    /// Spoken after what is already being said.
    case polite
    /// Spoken at once, and not cut off.
    case assertive
    /// The system's own priority.
    case standard
  }

  let text: String
  let politeness: Politeness

  /// The text with the priority VoiceOver reads from it.
  var attributed: AttributedString {
    var string = AttributedString(text)
    switch politeness {
    case .polite: string.accessibilitySpeechAnnouncementPriority = .low
    case .assertive: string.accessibilitySpeechAnnouncementPriority = .high
    case .standard: break
    }
    return string
  }
}

/// Held in the environment so that a test can record what is posted, and in what order.
struct AnnouncementPoster: Sendable {
  var post: @MainActor @Sendable (ScreenAnnouncement) -> Void

  static let voiceOver = AnnouncementPoster { announcement in
    AccessibilityNotification.Announcement(announcement.attributed).post()
  }
}

extension EnvironmentValues {
  @Entry var announcementPoster = AnnouncementPoster.voiceOver
}

private struct Announcing: ViewModifier {
  let announcement: ScreenAnnouncement
  @Environment(\.announcementPoster) private var poster

  func body(content: Content) -> some View {
    // Runs when the view appears and when the announcement changes, never for a redraw or a
    // change of width.
    content.task(id: announcement) { poster.post(announcement) }
  }
}

extension View {
  /// Announces `text` each time this view appears, and when the text changes (SHL-034).
  func announces(_ text: String, _ politeness: ScreenAnnouncement.Politeness) -> some View {
    modifier(Announcing(announcement: ScreenAnnouncement(text: text, politeness: politeness)))
  }
}
