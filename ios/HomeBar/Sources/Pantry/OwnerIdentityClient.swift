import Dependencies
import Foundation

/// The local owner (SHL-049, PAN-055; why: 002 research R6): a UUID generated once on first launch and kept
/// outside the pantry store, so v3 accounts can claim a device's records without a migration.
/// Injectable so a test can pin it — PAN-053's invariant cannot be asserted without a fixed owner.
struct OwnerIdentityClient: Sendable {
  var ownerID: @Sendable () -> UUID
}

extension OwnerIdentityClient: DependencyKey {
  static let storageKey = "com.homebar.ownerID"

  static let liveValue = OwnerIdentityClient {
    ownerID(in: .standard)
  }

  static let testValue = OwnerIdentityClient { UUID(uuidString: "00000000-0000-4000-8000-0000000000aa")! }

  /// Never null, never regenerated while the key survives. A value that is present but not a
  /// UUID is replaced, because a null or garbled owner is a contract violation, not a default.
  static func ownerID(in defaults: UserDefaults) -> UUID {
    if let stored = defaults.string(forKey: storageKey), let id = UUID(uuidString: stored) {
      return id
    }
    let id = UUID()
    defaults.set(id.uuidString, forKey: storageKey)
    return id
  }
}

extension DependencyValues {
  var ownerIdentity: OwnerIdentityClient {
    get { self[OwnerIdentityClient.self] }
    set { self[OwnerIdentityClient.self] = newValue }
  }
}
