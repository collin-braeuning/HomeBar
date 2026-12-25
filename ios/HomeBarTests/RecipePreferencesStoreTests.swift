import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

private let owner = UUID(uuidString: "00000000-0000-4000-8000-0000000000aa")!
private let recipeR = UUID(uuidString: "c3000000-0000-4000-8000-000000000001")!
private let recipeS = UUID(uuidString: "c3000000-0000-4000-8000-000000000002")!
private let time0 = Date(timeIntervalSince1970: 1_000)
private let time1 = Date(timeIntervalSince1970: 2_000)
private let time2 = Date(timeIntervalSince1970: 3_000)

private func makeStore(at url: URL? = nil) throws -> RecipePreferencesStore {
  RecipePreferencesStore(modelContainer: try RecipePreferencesStore.container(at: url))
}

private func temporaryStoreURL() -> URL {
  FileManager.default.temporaryDirectory.appendingPathComponent("preferences-\(UUID()).store")
}

/// contracts/recipe-preferences.md, "Expectations: favorites".
struct RecipeFavoriteStoreTests {
  @Test("F1: an empty store reads as no favorites, not as an error")
  func f1() async throws {
    #expect(try await makeStore().favorites(owner: owner).isEmpty)
  }

  @Test("F2: favoriting inserts one record with the owner, no deletion, and a timestamp")
  func f2() async throws {
    let store = try makeStore()
    #expect(try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0))
    let records = try await store.favoriteRecords(owner: owner)
    let record = try #require(records.first)
    #expect(records.count == 1)
    #expect(record.recipeID == recipeR && record.ownerID == owner)
    #expect(record.deletedAt == nil && record.updatedAt == time0)
  }

  @Test("F3: unfavoriting soft-deletes the same record and removes nothing")
  func f3() async throws {
    let store = try makeStore()
    try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0)
    let id = try #require(try await store.favoriteRecords(owner: owner).first).id
    try await store.setFavorite(recipeR, favorite: false, owner: owner, now: time1)
    let records = try await store.favoriteRecords(owner: owner)
    #expect(records.count == 1 && records[0].id == id)
    #expect(records[0].deletedAt == time1 && records[0].updatedAt == time1)
  }

  @Test("F4: favoriting again revives the same record; still exactly one for the recipe")
  func f4() async throws {
    let store = try makeStore()
    try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0)
    let id = try #require(try await store.favoriteRecords(owner: owner).first).id
    try await store.setFavorite(recipeR, favorite: false, owner: owner, now: time1)
    try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time2)
    let records = try await store.favoriteRecords(owner: owner)
    #expect(records.count == 1 && records[0].id == id)
    #expect(records[0].deletedAt == nil && records[0].updatedAt == time2)
  }

  @Test("F5: favoriting a favorite writes nothing and leaves updatedAt alone")
  func f5() async throws {
    let store = try makeStore()
    try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0)
    #expect(try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time1) == false)
    #expect(try await store.favoriteRecords(owner: owner).first?.updatedAt == time0)
  }

  @Test("F6: unfavoriting what is not a favorite writes nothing")
  func f6() async throws {
    let store = try makeStore()
    #expect(try await store.setFavorite(recipeR, favorite: false, owner: owner, now: time0) == false)
    #expect(try await store.favoriteRecords(owner: owner).isEmpty)
    try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0)
    try await store.setFavorite(recipeR, favorite: false, owner: owner, now: time1)
    #expect(try await store.setFavorite(recipeR, favorite: false, owner: owner, now: time2) == false)
    #expect(try await store.favoriteRecords(owner: owner).first?.updatedAt == time1)
  }

  @Test("F7: favorite, soft-deleted and untouched read as the favorite only")
  func f7() async throws {
    let store = try makeStore()
    try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0)
    try await store.setFavorite(recipeS, favorite: true, owner: owner, now: time0)
    try await store.setFavorite(recipeS, favorite: false, owner: owner, now: time1)
    #expect(try await store.favorites(owner: owner) == [recipeR])
  }
}

/// contracts/recipe-preferences.md, "Expectations: units".
struct RecipeUnitStoreTests {
  @Test("U1: an empty store has no unit")
  func u1() async throws {
    #expect(try await makeStore().unit(owner: owner) == nil)
  }

  @Test("U2: the first choice inserts one record with the owner and a timestamp")
  func u2() async throws {
    let store = try makeStore()
    #expect(try await store.setUnit(.milliliters, owner: owner, now: time0))
    let records = try await store.unitRecords(owner: owner)
    let record = try #require(records.first)
    #expect(records.count == 1)
    #expect(record.unit == "ml" && record.ownerID == owner)
    #expect(record.deletedAt == nil && record.updatedAt == time0)
    #expect(try await store.unit(owner: owner) == .milliliters)
  }

  @Test("U3: another unit updates the same record; still exactly one for the owner")
  func u3() async throws {
    let store = try makeStore()
    try await store.setUnit(.ounces, owner: owner, now: time0)
    let id = try #require(try await store.unitRecords(owner: owner).first).id
    try await store.setUnit(.parts, owner: owner, now: time1)
    let records = try await store.unitRecords(owner: owner)
    #expect(records.count == 1 && records[0].id == id)
    #expect(records[0].unit == "parts" && records[0].updatedAt == time1)
  }

  @Test("U4: the same unit writes nothing and leaves updatedAt alone")
  func u4() async throws {
    let store = try makeStore()
    try await store.setUnit(.ounces, owner: owner, now: time0)
    #expect(try await store.setUnit(.ounces, owner: owner, now: time1) == false)
    #expect(try await store.unitRecords(owner: owner).first?.updatedAt == time0)
  }

  @Test("U5: choosing oz, the default, with nothing saved is a choice, and is recorded")
  func u5() async throws {
    let store = try makeStore()
    #expect(try await store.setUnit(.ounces, owner: owner, now: time0))
    #expect(try await store.unitRecords(owner: owner).map(\.unit) == ["oz"])
    #expect(try await store.unit(owner: owner) == .ounces)
  }

  @Test("U6: an unknown stored unit reads as none and is not rewritten or deleted")
  func u6() async throws {
    let store = try makeStore()
    let stored = UnitPreferenceValue(
      id: UUID(), ownerID: owner, unit: "barspoons", updatedAt: time0, deletedAt: nil
    )
    try await store.insertUnitRecord(stored)
    #expect(try await store.unit(owner: owner) == nil)
    #expect(try await store.unitRecords(owner: owner) == [stored])
  }

  @Test("U7: a soft-deleted unit reads as none, and setting one revives the same record")
  func u7() async throws {
    let store = try makeStore()
    let deleted = UnitPreferenceValue(
      id: UUID(), ownerID: owner, unit: "parts", updatedAt: time0, deletedAt: time0
    )
    try await store.insertUnitRecord(deleted)
    #expect(try await store.unit(owner: owner) == nil)
    #expect(try await store.setUnit(.ounces, owner: owner, now: time1))
    let revived = UnitPreferenceValue(
      id: deleted.id, ownerID: owner, unit: "oz", updatedAt: time1, deletedAt: nil
    )
    #expect(try await store.unitRecords(owner: owner) == [revived])
  }
}

/// contracts/recipe-preferences.md, "Expectations: both".
@MainActor
struct RecipePreferencesStoreTests {
  @Test("B1: favorites and the unit survive closing and reopening the store")
  func b1() async throws {
    let url = temporaryStoreURL()
    defer { try? FileManager.default.removeItem(at: url) }
    do {
      let store = try makeStore(at: url)
      try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0)
      try await store.setFavorite(recipeS, favorite: true, owner: owner, now: time0)
      try await store.setUnit(.parts, owner: owner, now: time0)
    }
    let reopened = try makeStore(at: url)
    #expect(try await reopened.favorites(owner: owner) == [recipeR, recipeS])
    #expect(try await reopened.unit(owner: owner) == .parts)
  }

  @Test("B2: a store written at schema version 1 opens with the current schema")
  func b2() async throws {
    #expect(RecipePreferencesSchemaV1.versionIdentifier == .init(1, 0, 0))
    #expect(RecipePreferencesMigrationPlan.schemas.count == 1)
    let url = temporaryStoreURL()
    defer { try? FileManager.default.removeItem(at: url) }
    do { try await makeStore(at: url).setUnit(.ounces, owner: owner, now: time0) }
    #expect(FileManager.default.fileExists(atPath: url.path))
    #expect(try await makeStore(at: url).unit(owner: owner) == .ounces)
  }

  @Test("B3: another owner's records are invisible, and neither deleted nor adopted")
  func b3() async throws {
    let store = try makeStore()
    let other = UUID()
    try await store.setFavorite(recipeR, favorite: true, owner: other, now: time0)
    try await store.setUnit(.ounces, owner: other, now: time0)
    #expect(try await store.favorites(owner: owner).isEmpty)
    #expect(try await store.unit(owner: owner) == nil)
    try await store.setUnit(.parts, owner: owner, now: time1)
    #expect(try await store.favoriteRecords(owner: other).map(\.deletedAt) == [nil])
    #expect(try await store.unitRecords(owner: other).map(\.unit) == ["oz"])
  }

  @Test("B4: a favorite for a recipe the catalog lacks is not shown, and is kept")
  func b4() async throws {
    let catalog = try CatalogClient.decoding(
      loadCatalogData: { try Data(contentsOf: FixtureLoader.shippedCatalog) }
    ).load()
    let unknown = UUID()
    let store = try makeStore()
    try await store.setFavorite(unknown, favorite: true, owner: owner, now: time0)

    // What can be shown is the catalog's recipes that are favorites: none, and reading for that
    // deletes nothing.
    let favorites = try await store.favorites(owner: owner)
    #expect(favorites == [unknown])
    #expect(!catalog.recipes.isEmpty)
    #expect(catalog.recipes.filter { favorites.contains($0.id) }.isEmpty)

    let records = try await store.favoriteRecords(owner: owner)
    #expect(records.map(\.recipeID) == [unknown] && records.map(\.deletedAt) == [nil])
  }

  @Test("B5: favoriting twice without awaiting leaves one record, a favorite")
  func b5() async throws {
    let store = try makeStore()
    let first = Task.immediate {
      try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0)
    }
    let second = Task.immediate {
      try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time1)
    }
    _ = try await (first.value, second.value)
    let records = try await store.favoriteRecords(owner: owner)
    #expect(records.count == 1 && records[0].deletedAt == nil)
  }

  // `Task.immediate` hands each write to the store before the next is made, so the order is fixed.
  @Test("B6: favorite then unfavorite without awaiting ends soft-deleted on one record")
  func b6() async throws {
    let store = try makeStore()
    let first = Task.immediate {
      try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0)
    }
    let second = Task.immediate {
      try await store.setFavorite(recipeR, favorite: false, owner: owner, now: time1)
    }
    _ = try await (first.value, second.value)
    let records = try await store.favoriteRecords(owner: owner)
    #expect(records.count == 1 && records[0].deletedAt == time1)
  }

  @Test("B7: oz then parts without awaiting leaves one unit record, parts")
  func b7() async throws {
    let store = try makeStore()
    let first = Task.immediate { try await store.setUnit(.ounces, owner: owner, now: time0) }
    let second = Task.immediate { try await store.setUnit(.parts, owner: owner, now: time1) }
    _ = try await (first.value, second.value)
    #expect(try await store.unitRecords(owner: owner).map(\.unit) == ["parts"])
  }

  @Test("B8: every write is stamped with the injected owner")
  func b8() async throws {
    let store = try makeStore()
    let client = RecipePreferencesClient.backed(by: store, owner: owner, now: { time0 })
    try await client.setFavorite(recipeR, true)
    try await client.setUnit(.ounces)
    try await client.setFavorite(recipeR, false)
    #expect(try await store.favoriteRecords(owner: owner).map(\.ownerID) == [owner])
    #expect(try await store.unitRecords(owner: owner).map(\.ownerID) == [owner])
  }

  @Test("a stream that ends before subscribe arrives leaves no observer")
  func endedBeforeSubscribe() async throws {
    let store = try makeStore()
    let (_, continuation) = AsyncStream.makeStream(of: RecipePreferencesSnapshot.self)
    let token = UUID()
    await store.unsubscribe(token)
    await store.subscribe(token, continuation, owner: owner, report: { _, _ in })
    #expect(await store.observerCount == 0)

    let later = UUID()
    await store.subscribe(later, continuation, owner: owner, report: { _, _ in })
    #expect(await store.observerCount == 1)
    await store.unsubscribe(later)
    #expect(await store.observerCount == 0)
  }

  @Test("observe emits what is saved, then again after each change")
  func observe() async throws {
    let client = RecipePreferencesClient.inMemory(owner: owner)
    var emissions = client.observe().makeAsyncIterator()
    #expect(await emissions.next() == RecipePreferencesSnapshot(favorites: [], unit: nil))
    try await client.setUnit(.ounces)
    #expect(await emissions.next() == RecipePreferencesSnapshot(favorites: [], unit: .ounces))
    try await client.setFavorite(recipeR, true)
    #expect(await emissions.next() == RecipePreferencesSnapshot(favorites: [recipeR], unit: .ounces))
  }
}

/// A superseded write is a cancelled one, and the store itself refuses it.
struct RecipePreferencesCancellationTests {
  private func cancelled(_ write: @escaping @Sendable () async throws -> Bool) async throws -> Bool {
    let task = Task {
      withUnsafeCurrentTask { $0?.cancel() }
      return try await write()
    }
    return try await task.value
  }

  @Test("a favorite write from a cancelled task throws and changes nothing")
  func cancelledFavorite() async throws {
    let store = try makeStore()
    try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0)
    let before = try await store.favoriteRecords(owner: owner)
    await #expect(throws: CancellationError.self) {
      try await cancelled { try await store.setFavorite(recipeR, favorite: false, owner: owner, now: time1) }
    }
    await #expect(throws: CancellationError.self) {
      try await cancelled { try await store.setFavorite(recipeS, favorite: true, owner: owner, now: time1) }
    }
    #expect(try await store.favoriteRecords(owner: owner) == before)
  }

  @Test("a unit write from a cancelled task throws and changes nothing")
  func cancelledUnit() async throws {
    let store = try makeStore()
    await #expect(throws: CancellationError.self) {
      try await cancelled { try await store.setUnit(.ounces, owner: owner, now: time0) }
    }
    #expect(try await store.unitRecords(owner: owner).isEmpty)
    try await store.setUnit(.ounces, owner: owner, now: time0)
    let before = try await store.unitRecords(owner: owner)
    await #expect(throws: CancellationError.self) {
      try await cancelled { try await store.setUnit(.parts, owner: owner, now: time1) }
    }
    #expect(try await store.unitRecords(owner: owner) == before)
  }
}

struct RecipePreferencesFailureTests {
  private struct Unopenable: Error {}

  @Test("an unopenable store falls back to memory and reports `open` with the error's type only")
  func openFailureIsReported() {
    let reports = LockIsolated<[String]>([])
    var diagnostics = FixtureLoader.silentDiagnostics
    diagnostics.recordPreferencesFailure = { operation, errorType in
      reports.withValue { $0.append("\(operation):\(errorType)") }
    }
    _ = RecipePreferencesClient.liveContainer(
      storeURL: { throw Unopenable() }, diagnostics: diagnostics
    )
    #expect(reports.value == ["open:Unopenable"])
  }

  /// A real store made read-only, so it opens and reads but `save()` throws.
  @Test("a save that throws leaves nothing staged for a later write to commit")
  func failedSaveStagesNothing() async throws {
    let fileManager = FileManager.default
    let directory = fileManager.temporaryDirectory
      .appendingPathComponent("preferences-readonly-\(UUID().uuidString)")
    try fileManager.createDirectory(at: directory, withIntermediateDirectories: true)
    let url = directory.appendingPathComponent("RecipePreferences.store")
    do { _ = try RecipePreferencesStore.container(at: url) }  // creates the schema, then closes
    for file in try fileManager.contentsOfDirectory(atPath: directory.path) {
      try fileManager.setAttributes(
        [.posixPermissions: 0o444], ofItemAtPath: directory.appendingPathComponent(file).path
      )
    }
    try fileManager.setAttributes([.posixPermissions: 0o555], ofItemAtPath: directory.path)
    defer {
      try? fileManager.setAttributes([.posixPermissions: 0o755], ofItemAtPath: directory.path)
      try? fileManager.removeItem(at: directory)
    }
    let store = try makeStore(at: url)
    await #expect(throws: (any Error).self) {
      try await store.setUnit(.ounces, owner: owner, now: time0)
    }
    await #expect(throws: (any Error).self) {
      try await store.setFavorite(recipeR, favorite: true, owner: owner, now: time0)
    }
    #expect(try await store.unitRecords(owner: owner).isEmpty)
    #expect(try await store.favoriteRecords(owner: owner).isEmpty)
  }
}
