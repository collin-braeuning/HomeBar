import Foundation

/// filtering.md normalisation: trim, NFD, strip U+0300-U+036F, expand eszett, lowercase.
///
/// The one implementation. The decoder uses it to detect duplicates and the list uses it to
/// order; two copies that agree today would stop agreeing at the first edit. Android's
/// counterpart is `normalizeIngredientName`.
func normalizeIngredientName(_ name: String) -> String {
  let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
  let stripped = String(
    String.UnicodeScalarView(
      trimmed.decomposedStringWithCanonicalMapping.unicodeScalars.filter {
        !(0x0300...0x036F).contains($0.value)
      }
    )
  )
  return stripped.replacingOccurrences(of: "ß", with: "ss")
    .replacingOccurrences(of: "ẞ", with: "ss")
    .lowercased()
}
