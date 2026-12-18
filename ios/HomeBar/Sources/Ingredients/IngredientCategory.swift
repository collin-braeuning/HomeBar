/// The closed set of eight categories (`specs/002-ingredient-pantry/data-model.md`).
///
/// Decoding is deliberately strict: an unknown value fails rather than falling back to
/// `.other`. Silently reclassifying an ingredient the authoring tool got wrong is how a
/// category filter starts lying. Adding a ninth value is a format change.
enum IngredientCategory: String, CaseIterable, Equatable, Sendable {
  case spirit, liqueur, mixer, juice, syrup, bitters, garnish, other
}
