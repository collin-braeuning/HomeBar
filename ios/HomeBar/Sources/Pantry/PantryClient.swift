import Dependencies
import Foundation
import SwiftData

/// The pantry as the state layer sees it (contracts/pantry.md, "The boundary"). Only `Sendable`
/// value types cross: no `@Model`, no `ModelContext`.
struct PantryClient: Sendable {
  /// The ingredient ids currently owned.
  var owned: @Sendable () async throws -> Set<UUID>
  /// Sets the desired state. Idempotent.
  var setOwned: @Sendable (_ ingredientID: UUID, _ owned: Bool) async throws -> Void
  /// Emits the owned set now, and again after every change.
  var observe: @Sendable () -> AsyncStream<Set<UUID>>
}

struct PantryFailure: Error, Equatable {}

extension PantryClient: DependencyKey {
  /// The live pantry. If the on-disk store cannot be opened the app still runs on an in-memory
  /// one: marks then last only for the session, which is better than refusing to show the list.
  static let liveValue: PantryClient = {
    let container = liveContainer(
      storeURL: {
        try FileManager.default
          .url(for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true)
          .appendingPathComponent("pantry.store")
      },
      diagnostics: DiagnosticsClient.liveValue
    )
    return .backed(
      by: PantryStore(modelContainer: container), owner: OwnerIdentityClient.liveValue.ownerID(),
      now: { Date() }
    )
  }()

  /// The on-disk container, or, if it cannot be opened, an in-memory one after reporting the
  /// failure as `open`. FR-018's durability is knowingly not met on that path, so it is reported
  /// rather than absorbed (contracts/pantry.md, "When the store fails").
  static func liveContainer(
    storeURL: () throws -> URL, diagnostics: DiagnosticsClient
  ) -> ModelContainer {
    do {
      return try PantryStore.container(at: try storeURL())
    } catch {
      diagnostics.recordPantryFailure("open", String(describing: type(of: error)))
      // swiftlint:disable:next force_try
      return try! PantryStore.container()
    }
  }

  static let testValue = PantryClient(
    owned: { throw PantryFailure() }, setOwned: { _, _ in throw PantryFailure() },
    observe: { AsyncStream { $0.finish() } }
  )

  /// An in-memory pantry for state-layer tests. A real `PantryStore` over an in-memory container,
  /// so the transitions under test are the shipped ones, not a fake's.
  static func inMemory(owner: UUID, now: @escaping @Sendable () -> Date = { Date() }) -> PantryClient {
    // swiftlint:disable:next force_try
    .backed(by: PantryStore(modelContainer: try! PantryStore.container()), owner: owner, now: now)
  }

  static func backed(by store: PantryStore, owner: UUID, now: @escaping @Sendable () -> Date) -> PantryClient {
    let broadcaster = PantryBroadcaster()
    return PantryClient(
      owned: { try await store.owned(owner: owner) },
      setOwned: { id, owned in
        try Task.checkCancellation()  // a superseded write must not reach the store
        if try await store.setOwned(id, owned: owned, owner: owner, now: now()) {
          broadcaster.send(try await store.owned(owner: owner))
        }
      },
      observe: {
        let (stream, continuation) = AsyncStream.makeStream(of: Set<UUID>.self)
        let token = broadcaster.add(continuation)
        continuation.onTermination = { _ in broadcaster.remove(token) }
        Task { if let initial = try? await store.owned(owner: owner) { continuation.yield(initial) } }
        return stream
      }
    )
  }
}

/// Fan-out of owned-set changes to every observer.
final class PantryBroadcaster: @unchecked Sendable {
  private let lock = NSLock()
  private var continuations: [UUID: AsyncStream<Set<UUID>>.Continuation] = [:]

  func add(_ continuation: AsyncStream<Set<UUID>>.Continuation) -> UUID {
    lock.lock(); defer { lock.unlock() }
    let token = UUID()
    continuations[token] = continuation
    return token
  }

  func remove(_ token: UUID) {
    lock.lock(); defer { lock.unlock() }
    continuations[token] = nil
  }

  func send(_ owned: Set<UUID>) {
    lock.lock()
    let targets = Array(continuations.values)
    lock.unlock()
    for target in targets { target.yield(owned) }
  }
}

extension DependencyValues {
  var pantry: PantryClient {
    get { self[PantryClient.self] }
    set { self[PantryClient.self] = newValue }
  }
}
