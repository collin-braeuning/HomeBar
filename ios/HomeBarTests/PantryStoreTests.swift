import ComposableArchitecture
import Foundation
import Testing

@testable import HomeBar

/// PAN-058's rows (specs/areas/pantry.md): P1–P12 and P14 against a real in-memory SwiftData store.
/// P13 (orphans) is a state-layer behaviour and lives in `IngredientsFeatureTests`.
struct PantryStoreTests {
  let owner = UUID(uuidString: "00000000-0000-4000-8000-0000000000aa")!
  let firstID = UUID(uuidString: "b2000000-0000-4000-8000-000000000001")!
  let secondID = UUID(uuidString: "b2000000-0000-4000-8000-000000000002")!
  let thirdID = UUID(uuidString: "b2000000-0000-4000-8000-000000000003")!
  let time0 = Date(timeIntervalSince1970: 1_000)
  let time1 = Date(timeIntervalSince1970: 2_000)
  let time2 = Date(timeIntervalSince1970: 3_000)

  private func store() throws -> PantryStore { PantryStore(modelContainer: try PantryStore.container()) }

  @Test("P1: an empty store reads as empty, not as an error")
  func p1() async throws {
    #expect(try await store().owned(owner: owner).isEmpty)
  }

  @Test("P2: marking inserts one record with the owner, no deletion, and a timestamp")
  func p2() async throws {
    let store = try store()
    #expect(try await store.setOwned(firstID, owned: true, owner: owner, now: time0))
    let records = try await store.records(owner: owner)
    let record = try #require(records.first)
    #expect(records.count == 1)
    #expect(record.ingredientID == firstID && record.ownerID == owner)
    #expect(record.deletedAt == nil && record.updatedAt == time0)
  }

  @Test("P3: unmarking soft-deletes the same record and removes nothing")
  func p3() async throws {
    let store = try store()
    try await store.setOwned(firstID, owned: true, owner: owner, now: time0)
    let before = try #require(try await store.records(owner: owner).first)
    try await store.setOwned(firstID, owned: false, owner: owner, now: time1)
    let records = try await store.records(owner: owner)
    #expect(records.count == 1)
    #expect(records[0].id == before.id)
    #expect(records[0].deletedAt == time1 && records[0].updatedAt == time1)
  }

  @Test("P4: re-marking revives the existing record; still exactly one for the ingredient")
  func p4() async throws {
    let store = try store()
    try await store.setOwned(firstID, owned: true, owner: owner, now: time0)
    let id = try #require(try await store.records(owner: owner).first).id
    try await store.setOwned(firstID, owned: false, owner: owner, now: time1)
    try await store.setOwned(firstID, owned: true, owner: owner, now: time2)
    let records = try await store.records(owner: owner)
    #expect(records.count == 1 && records[0].id == id)
    #expect(records[0].deletedAt == nil && records[0].updatedAt == time2)
  }

  @Test("P5: marking what is already marked writes nothing and leaves updatedAt alone")
  func p5() async throws {
    let store = try store()
    try await store.setOwned(firstID, owned: true, owner: owner, now: time0)
    #expect(try await store.setOwned(firstID, owned: true, owner: owner, now: time1) == false)
    #expect(try await store.records(owner: owner).first?.updatedAt == time0)
  }

  @Test("P6: unmarking what is already unmarked writes nothing, with or without a tombstone")
  func p6() async throws {
    let store = try store()
    #expect(try await store.setOwned(firstID, owned: false, owner: owner, now: time0) == false)
    #expect(try await store.records(owner: owner).isEmpty)
    try await store.setOwned(firstID, owned: true, owner: owner, now: time0)
    try await store.setOwned(firstID, owned: false, owner: owner, now: time1)
    #expect(try await store.setOwned(firstID, owned: false, owner: owner, now: time2) == false)
    #expect(try await store.records(owner: owner).first?.updatedAt == time1)
  }

  @Test("P7: owned, soft-deleted and untouched read as the owned one only")
  func p7() async throws {
    let store = try store()
    try await store.setOwned(firstID, owned: true, owner: owner, now: time0)
    try await store.setOwned(secondID, owned: true, owner: owner, now: time0)
    try await store.setOwned(secondID, owned: false, owner: owner, now: time1)
    #expect(try await store.owned(owner: owner) == [firstID])
    _ = thirdID
  }

  @Test("P8: marks survive closing and reopening the store")
  func p8() async throws {
    let url = FileManager.default.temporaryDirectory.appendingPathComponent("pantry-\(UUID()).store")
    defer { try? FileManager.default.removeItem(at: url) }
    do {
      let store = PantryStore(modelContainer: try PantryStore.container(at: url))
      try await store.setOwned(firstID, owned: true, owner: owner, now: time0)
      try await store.setOwned(secondID, owned: true, owner: owner, now: time0)
    }
    let reopened = PantryStore(modelContainer: try PantryStore.container(at: url))
    #expect(try await reopened.owned(owner: owner) == [firstID, secondID])
  }

  @Test("P9: a store written at schema version 1 opens with the current schema")
  func p9() async throws {
    #expect(PantrySchemaV1.versionIdentifier == .init(1, 0, 0))
    #expect(PantryMigrationPlan.schemas.count == 1)
    let url = FileManager.default.temporaryDirectory.appendingPathComponent("pantry-v1-\(UUID()).store")
    defer { try? FileManager.default.removeItem(at: url) }
    try await PantryStore(modelContainer: try PantryStore.container(at: url))
      .setOwned(firstID, owned: true, owner: owner, now: time0)
    #expect(try await PantryStore(modelContainer: try PantryStore.container(at: url)).owned(owner: owner) == [firstID])
  }

  @Test("P10: another owner's records are invisible, and neither deleted nor adopted")
  func p10() async throws {
    let store = try store()
    let other = UUID()
    try await store.setOwned(firstID, owned: true, owner: other, now: time0)
    #expect(try await store.owned(owner: owner).isEmpty)
    let all = try await store.allRecords()
    #expect(all.count == 1)
    #expect(all[0].ownerID == other && all[0].deletedAt == nil)
  }

  @Test("P11: two marks of one ingredient in succession leave one owned record")
  func p11() async throws {
    let store = try store()
    async let firstWrite = store.setOwned(firstID, owned: true, owner: owner, now: time0)
    async let secondWrite = store.setOwned(firstID, owned: true, owner: owner, now: time1)
    _ = try await (firstWrite, secondWrite)
    #expect(try await store.records(owner: owner).count == 1)
    #expect(try await store.owned(owner: owner) == [firstID])
  }

  @Test("P12: mark then unmark, received in order, ends soft-deleted on one record")
  func p12() async throws {
    let store = try store()
    try await store.setOwned(firstID, owned: true, owner: owner, now: time0)
    try await store.setOwned(firstID, owned: false, owner: owner, now: time1)
    let records = try await store.records(owner: owner)
    #expect(records.count == 1 && records[0].deletedAt != nil)
    #expect(try await store.owned(owner: owner).isEmpty)
  }

  @Test("P14: every write is stamped with the injected owner, never null")
  func p14() async throws {
    let client = PantryClient.inMemory(owner: owner)
    try await client.setOwned(firstID, true)
    #expect(try await client.owned() == [firstID])
  }

  @Test("the live owner identity is generated once and then stable")
  func ownerIdentityIsStable() {
    let defaults = UserDefaults(suiteName: "pantry-owner-\(UUID())")!
    let first = OwnerIdentityClient.ownerID(in: defaults)
    #expect(OwnerIdentityClient.ownerID(in: defaults) == first)
    defaults.set("not a uuid", forKey: OwnerIdentityClient.storageKey)
    #expect(OwnerIdentityClient.ownerID(in: defaults) != first)
  }
}

struct PantryFallbackTests {
  private struct Unopenable: Error {}

  @Test("an unopenable on-disk store falls back to memory and reports `open` with the error's type only")
  func openFailureIsReported() {
    let reports = LockIsolated<[String]>([])
    var diagnostics = DiagnosticsClient(
      recordSkip: { _ in }, recordIngredientSkip: { _ in }, recordFailure: { _ in }
    )
    diagnostics.recordPantryFailure = { operation, error in
      reports.withValue { $0.append("\(operation.rawValue):\(error)") }
    }
    _ = PantryClient.liveContainer(storeURL: { throw Unopenable() }, diagnostics: diagnostics)
    #expect(reports.value == ["open:\(errorDetail(Unopenable()))"])
  }
}

struct PantryFailedSaveTests {
  let owner = UUID(uuidString: "00000000-0000-4000-8000-0000000000aa")!
  let firstID = UUID(uuidString: "b2000000-0000-4000-8000-000000000001")!

  /// A real on-disk store, created and closed, then made read-only and reopened, so that the
  /// store opens and reads but `save()` throws.
  private func readOnlyStore() throws -> (PantryStore, cleanup: () -> Void) {
    let directory = FileManager.default.temporaryDirectory
      .appendingPathComponent("pantry-readonly-\(UUID().uuidString)")
    try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
    let url = directory.appendingPathComponent("pantry.store")
    do { _ = try PantryStore.container(at: url) }  // creates the schema, then closes
    let fileManager = FileManager.default
    for file in try fileManager.contentsOfDirectory(atPath: directory.path) {
      try fileManager.setAttributes(
        [.posixPermissions: 0o444], ofItemAtPath: directory.appendingPathComponent(file).path
      )
    }
    try fileManager.setAttributes([.posixPermissions: 0o555], ofItemAtPath: directory.path)
    let store = PantryStore(modelContainer: try PantryStore.container(at: url))
    return (
      store,
      {
        try? fileManager.setAttributes([.posixPermissions: 0o755], ofItemAtPath: directory.path)
        try? fileManager.removeItem(at: directory)
      }
    )
  }

  @Test("a save that throws leaves nothing staged for a later write to commit")
  func failedSaveStagesNothing() async throws {
    let (store, cleanup) = try readOnlyStore()
    defer { cleanup() }
    await #expect(throws: (any Error).self) {
      try await store.setOwned(firstID, owned: true, owner: owner, now: Date())
    }
    #expect(try await store.owned(owner: owner).isEmpty)
    #expect(try await store.records(owner: owner).isEmpty)
  }
}
