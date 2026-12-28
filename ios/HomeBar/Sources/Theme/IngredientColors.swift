import SwiftUI

/// A category's colors: behind its icon, and filling the tile of an ingredient that is owned or not
/// (PAN-066, PAN-067).
struct IngredientColors: Sendable {
  let icon: Color
  let owned: Color
  let notOwned: Color
  /// Fills a "Worth buying next" suggestion (REC-076).
  let suggestion: Color

  static func of(_ category: IngredientCategory) -> IngredientColors {
    switch category {
    case .spirit: spirit
    case .liqueur: liqueur
    case .mixer: mixer
    case .juice: juice
    case .syrup: syrup
    case .bitters: bitters
    case .garnish: garnish
    case .other: other
    }
  }

  private static let spirit = IngredientColors(
    icon: Color(light: 0xFFC44D, dark: 0xFFC44D),
    owned: Color(light: 0xFFE5B1, dark: 0x6B542A),
    notOwned: Color(light: 0xFFF5E1, dark: 0x3D321F),
    suggestion: Color(light: 0xFFF1D1, dark: 0x493B22)
  )
  private static let liqueur = IngredientColors(
    icon: Color(light: 0xFF7F5E, dark: 0xFF7F5E),
    owned: Color(light: 0xFFC7B8, dark: 0x6B3A30),
    notOwned: Color(light: 0xFFE9E4, dark: 0x3D2522),
    suggestion: Color(light: 0xFFE5DD, dark: 0x492B26)
  )
  private static let mixer = IngredientColors(
    icon: Color(light: 0x76C9F2, dark: 0x76C9F2),
    owned: Color(light: 0xC3E7F9, dark: 0x375668),
    notOwned: Color(light: 0xE8F6FD, dark: 0x23333E),
    suggestion: Color(light: 0xDFF3FD, dark: 0x283C49)
  )
  private static let juice = IngredientColors(
    icon: Color(light: 0xCBE467, dark: 0xCBE467),
    owned: Color(light: 0xE8F3BC, dark: 0x576134),
    notOwned: Color(light: 0xF6FAE5, dark: 0x343824),
    suggestion: Color(light: 0xF1F8D4, dark: 0x3D4328)
  )
  private static let syrup = IngredientColors(
    icon: Color(light: 0xF79CC1, dark: 0xF79CC1),
    owned: Color(light: 0xFBD3E4, dark: 0x684556),
    notOwned: Color(light: 0xFEEEF4, dark: 0x3C2B35),
    suggestion: Color(light: 0xFDE7F0, dark: 0x47323E)
  )
  private static let bitters = IngredientColors(
    icon: Color(light: 0xB09AF5, dark: 0xB09AF5),
    owned: Color(light: 0xDCD3FB, dark: 0x4D446A),
    notOwned: Color(light: 0xF2EEFD, dark: 0x2E2A3F),
    suggestion: Color(light: 0xECE6FE, dark: 0x36314A)
  )
  private static let garnish = IngredientColors(
    icon: Color(light: 0x6BCD92, dark: 0x6BCD92),
    owned: Color(light: 0xBEE9CF, dark: 0x335844),
    notOwned: Color(light: 0xE6F6EC, dark: 0x21342C),
    suggestion: Color(light: 0xDEF5E7, dark: 0x263D32)
  )
  private static let other = IngredientColors(
    icon: Color(light: 0xA9B6C8, dark: 0xA9B6C8),
    owned: Color(light: 0xD9DFE7, dark: 0x4A4F58),
    notOwned: Color(light: 0xF0F3F6, dark: 0x2D3036),
    suggestion: Color(light: 0xE8EDF3, dark: 0x35383F)
  )
}
