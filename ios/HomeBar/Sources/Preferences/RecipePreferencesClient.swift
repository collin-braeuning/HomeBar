import Dependencies
import Foundation
import SwiftData

/// Favorites and the display unit as the state layer sees them
/// (`specs/008-recipe-options/contracts/recipe-preferences.md`, "The boundary"). Only `Sendable`
/// values cross.
struct RecipePreferencesClient: Sendable {
  var favorites: @Sendable () async throws -> Set<UUID>
  /// Sets the desired state. Idempotent.
  var setFavorite: @Sendable (_ recipeID: UUID, _ favorite: Bool) async throws -> Void
  /// `nil` when the person has never chosen one.
  var unit: @Sendable () async throws -> DisplayUnit?
  /// Idempotent.
  var setUnit: @Sendable (_ unit: DisplayUnit) async throws -> Void
  /// Emits what is saved now, and again after every change.
  var observe: @Sendable () -> AsyncStream<RecipePreferencesSnapshot>
}

struct RecipePreferencesFailure: Error, Equatable {}

extension RecipePreferencesClient: DependencyKey {
  /// The live store. If it cannot be opened the app runs on an in-memory one, and choices last
  /// only for the session.
  static let liveValue: RecipePreferencesClient = {
    let diagnostics = DiagnosticsClient.liveValue
    let container = liveContainer(
      storeURL: {
        try FileManager.default
          .url(for: .applicationSupportDirectory, in: .userDomainMask, appropriateFor: nil, create: true)
          .appendingPathComponent("RecipePreferences.store")
      },
      diagnostics: diagnostics
    )
    return .backed(
      by: RecipePreferencesStore(modelContainer: container),
      owner: OwnerIdentityClient.liveValue.ownerID(), now: { Date() }, diagnostics: diagnostics
    )
  }()

  /// The on-disk container, or, if it cannot be opened, an in-memory one after reporting `open`.
  static func liveContainer(
    storeURL: () throws -> URL, diagnostics: DiagnosticsClient
  ) -> ModelContainer {
    do {
      return try RecipePreferencesStore.container(at: try storeURL())
    } catch {
      diagnostics.recordPreferencesFailure("open", String(describing: type(of: error)))
      // swiftlint:disable:next force_try
      return try! RecipePreferencesStore.container()
    }
  }

  static let testValue = RecipePreferencesClient(
    favorites: { throw RecipePreferencesFailure() },
    setFavorite: { _, _ in throw RecipePreferencesFailure() },
    unit: { throw RecipePreferencesFailure() },
    setUnit: { _ in throw RecipePreferencesFailure() },
    observe: { AsyncStream { $0.finish() } }
  )

  /// A real store over an in-memory container, so tests and scenarios run the shipped
  /// transitions without touching the person's data.
  static func inMemory(
    owner: UUID, now: @escaping @Sendable () -> Date = { Date() }
  ) -> RecipePreferencesClient {
    // swiftlint:disable:next force_try
    let container = try! RecipePreferencesStore.container()
    return .backed(by: RecipePreferencesStore(modelContainer: container), owner: owner, now: now)
  }

  static func backed(
    by store: RecipePreferencesStore, owner: UUID, now: @escaping @Sendable () -> Date,
    diagnostics: DiagnosticsClient? = nil
  ) -> RecipePreferencesClient {
    let report: RecipePreferencesStore.Report = { operation, errorType in
      diagnostics?.recordPreferencesFailure(operation, errorType)
    }
    return RecipePreferencesClient(
      favorites: { try await store.favorites(owner: owner) },
      setFavorite: { id, favorite in
        try Task.checkCancellation()  // a superseded write must not reach the store
        try await store.setFavorite(id, favorite: favorite, owner: owner, now: now())
      },
      unit: { try await store.unit(owner: owner) },
      setUnit: { unit in
        try Task.checkCancellation()
        try await store.setUnit(unit, owner: owner, now: now())
      },
      observe: {
        let (stream, continuation) = AsyncStream.makeStream(of: RecipePreferencesSnapshot.self)
        let token = UUID()
        continuation.onTermination = { _ in Task { await store.unsubscribe(token) } }
        Task { await store.subscribe(token, continuation, owner: owner, report: report) }
        return stream
      }
    )
  }
}

extension DependencyValues {
  var recipePreferences: RecipePreferencesClient {
    get { self[RecipePreferencesClient.self] }
    set { self[RecipePreferencesClient.self] = newValue }
  }
}
