import SwiftUI

/// A valid catalog that contains no recipes (FR-006). Calm, nothing is wrong.
struct CatalogEmptyView: View {
  var body: some View {
    VStack(spacing: 12) {
      Image(systemName: "wineglass")
        .font(.largeTitle)
        .foregroundStyle(.secondary)
        .accessibilityHidden(true)
      Text("No recipes yet")
        .font(.title2.weight(.semibold))
      Text("The catalog is empty. Recipes will appear here once some are added.")
        .font(.body)
        .foregroundStyle(.secondary)
    }
    .multilineTextAlignment(.center)
    .padding()
    .frame(maxWidth: .infinity, maxHeight: .infinity)
    .accessibilityElement(children: .combine)
    .accessibilityLabel("No recipes yet. The catalog is empty.")
  }
}

/// The catalog as a whole could not be read (FR-007). Never shown for an empty catalog.
struct CatalogErrorView: View {
  var body: some View {
    VStack(spacing: 12) {
      Image(systemName: "exclamationmark.triangle")
        .font(.largeTitle)
        .foregroundStyle(.orange)
        .accessibilityHidden(true)
      Text("Couldn't load recipes")
        .font(.title2.weight(.semibold))
      Text("Something went wrong reading the recipe catalog. Try closing and reopening the app.")
        .font(.body)
        .foregroundStyle(.secondary)
    }
    .multilineTextAlignment(.center)
    .padding()
    .frame(maxWidth: .infinity, maxHeight: .infinity)
    .accessibilityElement(children: .combine)
    .accessibilityLabel("Error. Couldn't load recipes. Something went wrong reading the catalog.")
    .accessibilityAddTraits(.isStaticText)
  }
}

#Preview("Empty") { CatalogEmptyView() }
#Preview("Error") { CatalogErrorView() }
