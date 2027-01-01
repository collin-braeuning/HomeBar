# Contract: About, the Privacy Policy and the Store Forms

## About

A sheet over the recipe list, closed like the filter sheet. It isn't a third destination (SHL-001).
State: whether reports are on. Events: the switch changed, the privacy policy was pressed, closed.

| Element | String |
|---|---|
| The button, spoken | `About HomeBar` |
| Title | `About HomeBar` |
| Version | `Version <version>` |
| Switch | `Send crash and error reports` |
| Under the switch | `When HomeBar crashes or something goes wrong, it sends a report so it can be fixed. Your ingredients and favorites are never in it.` |
| Link | `Privacy policy` |
| Close | `Done` |

- The button is an icon with no text: `info.circle` on iOS and Material's outlined `Info` on Android. It sits before the
  Filter button, and stays when Filter isn't offered (REC-006).
- The switch is one control for assistive technology, and the text under it is read with it.
- On a half-open foldable, and at the largest text size, the sheet follows SHL-021 to SHL-025, SHL-032 and SHL-033.
- New screenshot scenarios: About on a compact window, light and dark, and on an expanded window, light.
- If 016 adds an Account screen later, the same three things can move there. Nothing else depends on where they are.

## The privacy policy: a draft for Collin

This is Collin's statement to make, so nothing here is published until he has read it and filled in the two blanks.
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
> **How long it is kept.** Google keeps crash reports for 90 days and then starts deleting them.
>
> **Turning it off.** Open About in HomeBar and turn off "Send crash and error reports". Nothing more is sent from then on.
>
> **Questions, or to have reports deleted:** [contact address]

## The store forms: suggested answers

Only Collin can submit these, and they are statements he makes. Before answering, compare them with the two Firebase
pages in [research.md](../research.md#sources), and on iOS with the privacy report Xcode makes from the archived build.

| Form | Suggested answer |
|---|---|
| Apple, App Privacy | Collected: **Crash Data** and **Other Diagnostic Data**. Purpose: App Functionality. Not linked to the person. Not used for tracking |
| Google Play, Data safety | Collected, not shared: **Crash logs**, **Diagnostics** and **Device or other IDs** (the random installation number). Purpose: Analytics, which is where Play puts crash diagnosis. Optional, because of the switch. Encrypted in transit |
| Both | The privacy policy's address |

The iOS app also needs its own privacy manifest, `PrivacyInfo.xcprivacy`. It has none today, although it already uses
`UserDefaults`, which Apple requires a manifest to declare. It declares `UserDefaults` with reason `CA92.1`, the two data
types above, and no tracking.
