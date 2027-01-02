import ComposableArchitecture
import SwiftUI

/// Settings in the system's own grouped form (SHL-059). At a hinge the form is on one side of it
/// (SHL-061).
struct SettingsView: View {
  let store: StoreOf<SettingsFeature>

  @Environment(\.stubbedHingeRegions) private var regions

  /// Short enough lines to read in a wide window (SHL-061).
  private static let maximumWidth: CGFloat = 600

  var body: some View {
    NavigationStack {
      GeometryReader { proxy in
        let placement = MessagePlacement.make(
          contentWidth: proxy.size.width, folds: regions ?? proxy.hingeRegions
        )
        form
          .frame(width: min(Self.maximumWidth, placement.width))
          .padding(.leading, placement.offset)
          .frame(maxWidth: .infinity, alignment: .leading)
      }
      .background(Palette.page.ignoresSafeArea())
      .navigationTitle(Copy.Destination.settings)
    }
  }

  private var form: some View {
    Form {
      Section {
        Text(Copy.Settings.whatIsSent)
        Button(Copy.Settings.privacyPolicy) { store.send(.privacyPolicyTapped) }
          .underline()
          .accessibilityRemoveTraits(.isButton)
          .accessibilityAddTraits(.isLink)
        Text(Copy.Settings.version(store.version))
          .foregroundStyle(Palette.quietInk)
      }
      .listRowBackground(Palette.panel)

      if store.reportingTest {
        Section {
          Button(ReportingTest.crash) { store.send(.testCrashTapped) }
          Button(ReportingTest.error) { store.send(.testErrorTapped) }
        }
        .listRowBackground(Palette.panel)
      }
    }
    .scrollContentBackground(.hidden)
  }
}
