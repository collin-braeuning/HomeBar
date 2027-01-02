# Contract: Settings, the Privacy Policy and the Store Forms

## Settings

A third top-level destination, after Recipes and Ingredients. Event: the privacy policy was pressed.

| Element | String |
|---|---|
| Destination label, and the screen's title | `Settings` |
| What is sent | `When HomeBar crashes or something goes wrong, it sends a report so it can be fixed. Your ingredients and favorites are never in it.` |
| Link | `Privacy policy` |
| Version | `Version <version>` |

- The rows are in that order, in each platform's own settings style. The destination's icon is `gearshape` on iOS and
  Material's filled `Settings` on Android.
- The title is a heading to assistive technology.
- It shows nothing from the catalog, so it has no loading, empty or error state.
- On a half-open foldable, and at the largest text size, the screen follows SHL-021 to SHL-025, SHL-032 and SHL-033.
- On Android, Back from Settings goes to Recipes, as it does from Ingredients.
- Debug builds can start on it with the start value `settings` (SHL-009).
- New screenshot scenarios: `settings` at both sizes, light, and `settings-dark`, compact.
- 016 plans an Account tab. That would be a fourth destination, so 016 should decide whether Account goes inside Settings.

## The privacy policy: a draft for Collin

This is Collin's statement to make, so nothing here is published until he has read it and filled in the date.
It would live at `docs/privacy.md`, published with GitHub Pages.

> **HomeBar privacy policy**
>
> Last updated: [date]
>
> **What stays on your phone.** The ingredients you own, your favorites and your settings are saved on your phone.
> HomeBar doesn't send them anywhere. If your phone backs up its apps, that backup includes them.
>
> **What HomeBar sends.** When the app crashes or can't do something, such as saving a change, it sends a report. The
> report has what the app was doing in its code, the app's version, your phone's model and system version, details such as
> free memory and storage, and a random number for this installation of the app. It doesn't have your name, your
> ingredients or your favorites, and HomeBar doesn't use it to find out who you are. The app also sends basic information
> about when it was opened, to work out how often it crashes.
>
> **Who gets it.** Reports go to Firebase Crashlytics, a service run by Google, which handles them for HomeBar. They are
> used only to find and fix problems. They aren't sold or used for ads.
>
> **How long it is kept.** Google keeps crash reports for 90 days and then starts deleting them. Reports don't say who they
> came from, so HomeBar can't find or delete one person's reports before then.
>
> **Stopping it.** HomeBar has no setting that turns reports off. Removing the app stops them.
>
> **Questions:** braeuning.collin.dev@gmail.com

## The store forms: suggested answers

Only Collin can submit these, and they are statements he makes. Before answering, compare them with the two Firebase
pages in [research.md](../research.md#sources), and on iOS with the privacy report Xcode makes from the archived build.

| Form | Suggested answer |
|---|---|
| Apple, App Privacy | Collected: **Crash Data** and **Other Diagnostic Data**. Purpose: App Functionality. Not linked to the person. Not used for tracking |
| Google Play, Data safety | Collected, not shared: **Crash logs**, **Diagnostics** and **Device or other IDs** (the random installation number). Purpose: Analytics, which is where Play puts crash diagnosis. Required, because a person can't turn it off. Encrypted in transit. No way to ask for deletion, because reports can't be matched to a person |
| Both | The privacy policy's address |

The iOS app also needs its own privacy manifest, `PrivacyInfo.xcprivacy`. It has none today, although it already uses
`UserDefaults`, which Apple requires a manifest to declare. It declares `UserDefaults` with reason `CA92.1`, the two data
types above, and no tracking.
