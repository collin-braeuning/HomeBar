import ComposableArchitecture
import SwiftUI

/// Settings in the system's own grouped form (SHL-059). At a hinge the form is on one side of it
/// (SHL-061).
struct SettingsView: View {
  let store: StoreOf<SettingsFeature>

  @Environment(\.stubbedHingeRegions) private var regions

  var body: some View {
    NavigationStack {
      GeometryReader { proxy in
        let placement = MessagePlacement.make(
          contentWidth: proxy.size.width, folds: regions ?? proxy.hingeRegions
        )
        form
          .frame(width: placement.width)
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
          .foregroundStyle(.secondary)
      }
      .listRowBackground(Palette.panel)
    }
    .scrollContentBackground(.hidden)
  }
}
